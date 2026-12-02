package engine;

import config.AppConfig;
import dao.FraudRuleDAO;
import exception.FraudDetectionException;
import model.CreditCardTransaction;
import model.FraudRule;
import model.Transaction;
import model.TransactionRiskFactor;
import model.WireTransaction;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Deterministic Rule-Based Fraud Detection Engine.
 * Evaluates configurable database-managed fraud rules (via FraudRuleDAO),
 * multi-window velocity spikes, geolocation corridors, device trust, and payment rail checks.
 */
public class RuleBasedEngine implements FraudDetectionEngine {

    private static final String ENGINE_NAME = "RULE_BASED";

    private static final Set<String> HIGH_RISK_REGIONS = Set.of(
            "NG", "LAGOS", "KP", "IR", "SY", "RU", "MOSCOW", "KY", "VG", "SOMALIA"
    );

    @Override
    public String getEngineName() {
        return ENGINE_NAME;
    }

    @Override
    public FraudEvaluationResult evaluate(Transaction tx, Map<String, Object> context) throws FraudDetectionException {
        if (tx == null) {
            throw new FraudDetectionException("Transaction cannot be null for rule evaluation");
        }

        AppConfig config = AppConfig.getInstance();
        double monitorThreshold = config.getMonitorThreshold();
        double flagThreshold = config.getFlagThreshold();
        double blockThreshold = config.getBlockThreshold();
        double highAmountThreshold = config.getHighAmountThreshold();
        int maxVelocityAllowed = config.getVelocityMaxCount();
        boolean isSimulation = context != null && Boolean.TRUE.equals(context.get("simulationMode"));

        List<String> triggeredRules = new ArrayList<>();
        List<TransactionRiskFactor> riskFactors = new ArrayList<>();
        Map<String, Double> breakdown = new HashMap<>();

        double accumulatedRisk = 0.0;

        // 1. Base intrinsic payment rail risk (Polymorphic method)
        double baseRailRisk = tx.calculateBaseRiskFactor();
        accumulatedRisk += baseRailRisk;
        breakdown.put("Payment Rail Base Factor", baseRailRisk);
        if (baseRailRisk > 0.30) {
            triggeredRules.add("HIGH_BASE_RAIL_RISK");
            riskFactors.add(new TransactionRiskFactor(tx.getTransactionId(), "HIGH_BASE_RAIL_RISK", "PAYMENT_RAIL",
                    baseRailRisk, "This payment method or destination corridor carries elevated baseline risk."));
        }

        // 2. Dynamic DB-Configured Fraud Rules
        FraudRuleDAO ruleDAO = new FraudRuleDAO();
        try {
            List<FraudRule> activeRules = ruleDAO.findEnabledRules();
            double txAmt = tx.getAmount() != null ? tx.getAmount().doubleValue() : 0.0;
            int velCount = getContextInt(context, "recentTransactionCount");
            String knownLocations = context != null ? (String) context.get("knownLocations") : null;
            boolean deviceUntrusted = context != null && Boolean.FALSE.equals(context.get("deviceTrusted"));
            String locUpper = tx.getLocation() != null ? tx.getLocation().toUpperCase() : "";

            for (FraudRule rule : activeRules) {
                boolean matched = switch (rule.getRuleType()) {
                    case AMOUNT -> txAmt > rule.getThresholdValue();
                    case LOCATION -> containsHighRiskRegion(locUpper)
                            || (knownLocations != null && !knownLocations.isBlank()
                                && GeoLocationService.evaluateLocationRisk(tx.getLocation(), knownLocations) >= 0.70);
                    case VELOCITY -> velCount >= rule.getThresholdValue();
                    case DEVICE -> deviceUntrusted || (tx.getDeviceFingerprint() != null && tx.getDeviceFingerprint().startsWith("dev-fp-unknown"));
                    case PATTERN -> (tx instanceof CreditCardTransaction cc && !cc.isCvvVerified())
                            || (tx instanceof WireTransaction wt && (wt.getSwiftCode() == null || wt.getSwiftCode().length() < 8));
                };
                if (matched) {
                    accumulatedRisk += rule.getRiskWeight();
                    triggeredRules.add(rule.getRuleCode());
                    breakdown.put(rule.getRuleName(), rule.getRiskWeight());
                    riskFactors.add(new TransactionRiskFactor(tx.getTransactionId(), rule.getRuleCode(),
                            rule.getRuleType().name(), rule.getRiskWeight(),
                            buildSafeRuleExplanation(rule)));
                    if (!isSimulation) {
                        ruleDAO.incrementTriggerCount(rule.getRuleCode());
                    }
                }
            }
        } catch (Exception ignored) {
            // Fallback seamlessly to deterministic baseline checks if rule query is unavailable
        }

        // 3. Multi-Window Velocity & Escalation Checks
        int vel1m = getContextInt(context, "velocity1mCount");
        int vel5m = getContextInt(context, "velocity5mCount");
        int vel1h = getContextInt(context, "velocity1hCount");
        int recentFailed = getContextInt(context, "recentFailedCount");
        int recentWindowCount = getContextInt(context, "recentTransactionCount");

        double velocityRisk = 0.0;
        if (vel1m >= config.getVelocity1mMax() || vel5m >= config.getVelocity5mMax() || vel1h >= config.getVelocity1hMax()) {
            velocityRisk = 0.40;
            triggeredRules.add("MULTI_WINDOW_VELOCITY_SPIKE");
            riskFactors.add(new TransactionRiskFactor(tx.getTransactionId(), "MULTI_WINDOW_VELOCITY_SPIKE", "VELOCITY",
                    velocityRisk, "Unusual rapid sequence of multiple transactions detected within a short time window."));
        } else if (recentWindowCount >= maxVelocityAllowed) {
            velocityRisk = 0.35;
            triggeredRules.add("VELOCITY_SPIKE (" + recentWindowCount + " transactions)");
            riskFactors.add(new TransactionRiskFactor(tx.getTransactionId(), "VELOCITY_SPIKE", "VELOCITY",
                    velocityRisk, "Higher-than-normal transaction frequency detected for your account."));
        }
        if (recentFailed >= 2) {
            double failPenalty = 0.30;
            velocityRisk += failPenalty;
            triggeredRules.add("REPEATED_FAILED_ATTEMPTS (" + recentFailed + ")");
            riskFactors.add(new TransactionRiskFactor(tx.getTransactionId(), "REPEATED_FAILED_ATTEMPTS", "VELOCITY",
                    failPenalty, "Repeated declined or flagged attempts were observed prior to this payment."));
        }
        accumulatedRisk += velocityRisk;
        breakdown.put("Velocity & Sequence Anomaly", velocityRisk);

        // 4. High-Amount Baseline (when not already escalated by DB rules)
        BigDecimal amount = tx.getAmount() != null ? tx.getAmount() : BigDecimal.ZERO;
        if (amount.doubleValue() > highAmountThreshold && !triggeredRules.contains("RULE_HIGH_AMOUNT_WIRE")) {
            accumulatedRisk += 0.25;
            triggeredRules.add("HIGH_AMOUNT_DEVIATION (>" + highAmountThreshold + ")");
            riskFactors.add(new TransactionRiskFactor(tx.getTransactionId(), "HIGH_AMOUNT_DEVIATION", "AMOUNT",
                    0.25, "Payment value exceeds standard transaction limits."));
        }

        // 5. Geographic Check (without assuming every foreign city is fraud)
        String knownLocs = context != null ? (String) context.get("knownLocations") : null;
        double geoRisk = GeoLocationService.evaluateLocationRisk(tx.getLocation(), knownLocs);
        if (geoRisk >= 0.70 && !triggeredRules.contains("RULE_HIGH_RISK_GEO")) {
            accumulatedRisk += 0.35;
            triggeredRules.add("HIGH_RISK_GEOGRAPHIC_LOCATION (" + tx.getLocation() + ")");
            riskFactors.add(new TransactionRiskFactor(tx.getTransactionId(), "HIGH_RISK_GEO", "GEOGRAPHY",
                    0.35, "Transaction originated from an elevated-risk geographic location (" + tx.getLocation() + ")."));
        } else if (geoRisk >= 0.25) {
            accumulatedRisk += 0.12;
        }
        breakdown.put("Geographic Risk", geoRisk);

        // Clamp final score between 0.0 and 1.0
        double finalScore = Math.min(1.0, Math.max(0.0, accumulatedRisk));

        Transaction.Status status = classifyScore(finalScore, monitorThreshold, flagThreshold, blockThreshold);
        String explanation = buildExplanation(status, finalScore, monitorThreshold, flagThreshold, blockThreshold, triggeredRules);

        return new FraudEvaluationResult(finalScore, status, breakdown, triggeredRules, explanation, riskFactors);
    }

    public static Transaction.Status classifyScore(double score, double monitorThreshold,
                                                   double flagThreshold, double blockThreshold) {
        if (score >= blockThreshold) return Transaction.Status.BLOCKED;
        if (score >= flagThreshold) return Transaction.Status.REVIEW;
        if (score >= monitorThreshold) return Transaction.Status.MONITOR;
        return Transaction.Status.APPROVED;
    }

    private String buildExplanation(Transaction.Status status, double score, double monitor, double flag,
                                    double block, List<String> rules) {
        String joined = rules.isEmpty() ? "Baseline checks" : String.join(", ", rules);
        return switch (status) {
            case BLOCKED -> String.format("BLOCKED by Deterministic Rule Engine (Score: %.2f >= %.2f). Triggered: %s", score, block, joined);
            case REVIEW -> String.format("UNDER REVIEW by Deterministic Rule Engine (Score: %.2f >= %.2f). Triggered: %s", score, flag, joined);
            case MONITOR -> String.format("MONITORED by Deterministic Rule Engine (Score: %.2f >= %.2f). Notes: %s", score, monitor, joined);
            case APPROVED -> String.format("APPROVED by Deterministic Rule Engine (Score: %.2f < %.2f). All standard checks passed.", score, monitor);
        };
    }

    private String buildSafeRuleExplanation(FraudRule rule) {
        return switch (rule.getRuleType()) {
            case AMOUNT -> "Transaction amount exceeded configured security threshold.";
            case LOCATION -> "Transaction originated from an unfamiliar or elevated-risk region.";
            case VELOCITY -> "Unusual rapid transaction frequency detected on your account.";
            case DEVICE -> "Payment initiated from a newly seen or unrecognized device.";
            case PATTERN -> "Payment security verification check raised an anomaly flag.";
        };
    }

    private boolean containsHighRiskRegion(String locUpper) {
        for (String region : HIGH_RISK_REGIONS) {
            if (locUpper.contains(region)) return true;
        }
        return false;
    }

    private int getContextInt(Map<String, Object> context, String key) {
        if (context == null || !context.containsKey(key)) return 0;
        Object val = context.get(key);
        return (val instanceof Number) ? ((Number) val).intValue() : 0;
    }
}
