package engine;

import config.AppConfig;
import exception.FraudDetectionException;
import model.Transaction;
import model.TransactionRiskFactor;
import model.UserBehaviorProfile;
import model.WireTransaction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Weighted Heuristic & Statistical Anomaly Scoring Engine.
 * Note: Implements statistical Z-Score normalization, sigmoid scaling, spherical Haversine travel
 * physics, behavioral deviation comparison, and graph fan-in heuristics (not a gradient-trained neural model).
 */
public class MLAnomalyEngine implements FraudDetectionEngine {

    private static final String ENGINE_NAME = "ML_ANOMALY";

    @Override
    public String getEngineName() {
        return ENGINE_NAME;
    }

    @Override
    public FraudEvaluationResult evaluate(Transaction tx, Map<String, Object> context) throws FraudDetectionException {
        if (tx == null) {
            throw new FraudDetectionException("Transaction cannot be null for statistical anomaly evaluation");
        }

        AppConfig config = AppConfig.getInstance();
        double monitorThreshold = config.getMonitorThreshold();
        double flagThreshold = config.getFlagThreshold();
        double blockThreshold = config.getBlockThreshold();

        double weightAmount = config.getMLWeightAmount();
        double weightLocation = config.getMLWeightLocation();
        double weightDevice = config.getMLWeightDevice();
        double weightVelocity = config.getMLWeightVelocity();
        double weightBaseRail = 0.15;

        double highAmountLimit = config.getHighAmountThreshold();
        double rawAmount = tx.getAmount() != null ? tx.getAmount().doubleValue() : 0.0;

        List<String> triggeredRules = new ArrayList<>();
        List<TransactionRiskFactor> riskFactors = new ArrayList<>();

        // 1. Amount Anomaly & Statistical Z-Score
        double fAmount = Math.min(1.0, Math.pow(rawAmount / Math.max(1.0, highAmountLimit * 1.5), 1.3));
        double zScore = 0.0;

        UserBehaviorProfile profile = (context != null && context.get("behaviorProfile") instanceof UserBehaviorProfile p)
                ? p : null;

        if (context != null && context.containsKey("userMeanAmount") && context.containsKey("userStdDevAmount")) {
            double mean = ((Number) context.get("userMeanAmount")).doubleValue();
            double stdDev = Math.max(10.0, ((Number) context.get("userStdDevAmount")).doubleValue());
            zScore = (rawAmount - mean) / stdDev;
            if (zScore > 3.0) {
                fAmount = Math.max(fAmount, sigmoid(zScore - 2.0));
            }
        }

        // Rapid amount escalation compared to user's recent N transactions
        double recentAvgAmount = (context != null && context.get("recentAvgAmount") instanceof Number n) ? n.doubleValue() : 0.0;
        if (recentAvgAmount > 0 && rawAmount > recentAvgAmount * 4.0 && rawAmount > 1000.0) {
            fAmount = Math.max(fAmount, 0.78);
            triggeredRules.add("RAPID_AMOUNT_ESCALATION");
            riskFactors.add(new TransactionRiskFactor(tx.getTransactionId(), "RAPID_AMOUNT_ESCALATION", "AMOUNT",
                    0.35, String.format("Sudden payment escalation compared to your recent activity ($%,.2f vs avg $%,.2f).", rawAmount, recentAvgAmount)));
        }

        // 2. Behavioral Profiling Deviation
        BehavioralProfiler.BehavioralAssessment behaviorEval = BehavioralProfiler.evaluate(tx, profile);
        double fBehavior = behaviorEval.behavioralRiskScore;
        if (behaviorEval.zScore > zScore) {
            zScore = behaviorEval.zScore;
        }
        triggeredRules.addAll(behaviorEval.triggeredCodes);
        riskFactors.addAll(behaviorEval.factors);

        // 3. Multi-Window Velocity Spike Feature
        int recentCount = getContextInt(context, "recentTransactionCount");
        int vel1m = getContextInt(context, "velocity1mCount");
        int vel5m = getContextInt(context, "velocity5mCount");
        int vel1h = getContextInt(context, "velocity1hCount");
        int recentFailed = getContextInt(context, "recentFailedCount");

        double velocityRatio = (double) recentCount / Math.max(1, config.getVelocityMaxCount());
        double fVelocity = Math.min(1.0, Math.pow(velocityRatio, 1.5));
        if (vel1m >= config.getVelocity1mMax()) fVelocity = Math.max(fVelocity, 0.85);
        if (vel5m >= config.getVelocity5mMax()) fVelocity = Math.max(fVelocity, 0.75);
        if (vel1h >= config.getVelocity1hMax()) fVelocity = Math.max(fVelocity, 0.70);
        if (recentFailed >= 2) fVelocity = Math.max(fVelocity, 0.80);

        // 4. Geographic Risk & Haversine Impossible Travel Speed
        String location = (tx.getLocation() != null) ? tx.getLocation() : "UNKNOWN";
        String knownLocations = profile != null ? profile.getCommonLocations()
                : (context != null ? (String) context.get("knownLocations") : null);
        double fLocation = GeoLocationService.evaluateLocationRisk(location, knownLocations);

        boolean impossibleTravel = false;
        double travelSpeedKmh = 0.0;
        String prevLoc = (context != null && context.containsKey("prevLocation"))
                ? (String) context.get("prevLocation")
                : (profile != null ? profile.getLastLocation() : null);
        Long prevTime = (context != null && context.get("prevTimestamp") instanceof Number n)
                ? n.longValue()
                : (profile != null && profile.getLastTxTimestamp() != null ? profile.getLastTxTimestamp().getTime() : null);

        if (prevLoc != null && prevTime != null && !prevLoc.equalsIgnoreCase(location)) {
            long currTime = (tx.getTimestamp() != null) ? tx.getTimestamp().getTime() : System.currentTimeMillis();
            GeoLocationService.TravelFeasibility feasibility =
                    GeoLocationService.evaluateTravelVelocity(prevLoc, prevTime, location, currTime);
            if (feasibility.isImpossible) {
                impossibleTravel = true;
                travelSpeedKmh = feasibility.speedKmh;
                fLocation = 0.98;
            }
        }

        // 5. Device Fingerprint & Trusted Device Verification
        String deviceFp = (tx.getDeviceFingerprint() != null) ? tx.getDeviceFingerprint() : "";
        double fDevice = 0.12;
        boolean explicitUntrusted = context != null && Boolean.FALSE.equals(context.get("deviceTrusted"));
        if (deviceFp.isBlank() || deviceFp.startsWith("dev-fp-unknown")) {
            fDevice = 0.85;
        } else if (deviceFp.contains("bot") || deviceFp.contains("proxy") || deviceFp.contains("vpn")) {
            fDevice = 0.95;
        } else if (explicitUntrusted) {
            fDevice = 0.72;
        }

        // 6. Intrinsic Payment Rail Risk Factor (Card Luhn/BIN + Wire heuristics)
        double fRail = tx.calculateBaseRiskFactor();

        // 7. Composite Weighted Risk Aggregation
        double weightBehavior = 0.22;
        double totalWeight = weightAmount + weightLocation + weightDevice + weightVelocity + weightBaseRail
                + (fBehavior > 0.0 ? weightBehavior : 0.0);
        if (totalWeight <= 0.0) totalWeight = 1.0;

        double weightedScore = (fAmount * weightAmount)
                + (fLocation * weightLocation)
                + (fDevice * weightDevice)
                + (fVelocity * weightVelocity)
                + (fRail * weightBaseRail)
                + (fBehavior > 0.0 ? fBehavior * weightBehavior : 0.0);

        double compositeRisk = weightedScore / totalWeight;

        // Compound risk amplification when high outlier coincides with risky geo or untrusted device
        if (fAmount > 0.7 && (fLocation > 0.7 || fDevice > 0.7)) {
            compositeRisk = Math.min(1.0, compositeRisk * 1.18);
        }
        if (fBehavior >= 0.55 && fDevice >= 0.70) {
            compositeRisk = Math.max(compositeRisk, 0.78);
        }
        if (impossibleTravel) {
            compositeRisk = Math.max(compositeRisk, 0.95);
        }

        // 8. Graph Relationship & Money Mule Syndicate Detection
        boolean isSimulation = context != null && Boolean.TRUE.equals(context.get("simulationMode"));
        AccountRelationshipGraph.GraphAnomalyResult graphResult = null;
        if (tx instanceof WireTransaction wt && !isSimulation) {
            String src = "USER-" + tx.getUserId();
            String dst = wt.getRecipientAccount();
            if (dst != null && !dst.isBlank()) {
                graphResult = AccountRelationshipGraph.getInstance().recordAndEvaluate(src, dst, rawAmount);
                if (graphResult.isMuleCandidate() || graphResult.isCyclicTransfer()) {
                    compositeRisk = Math.max(compositeRisk, graphResult.getGraphRiskScore());
                }
            }
        }

        // 9. Feature Breakdown & User-Friendly Risk Explanations
        Map<String, Double> breakdown = new HashMap<>();
        breakdown.put("Amount Anomaly Heuristic", round2(fAmount));
        breakdown.put("Velocity Sequence Heuristic", round2(fVelocity));
        breakdown.put("Geographic Entropy Heuristic", round2(fLocation));
        breakdown.put("Device Trust Heuristic", round2(fDevice));
        breakdown.put("Payment Rail Factor", round2(fRail));
        breakdown.put("Behavioral Deviation", round2(fBehavior));

        if (impossibleTravel) {
            triggeredRules.add(String.format("IMPOSSIBLE_TRAVEL_SPEED (Speed: %,.0f km/h > 900 km/h)", travelSpeedKmh));
            riskFactors.add(new TransactionRiskFactor(tx.getTransactionId(), "IMPOSSIBLE_TRAVEL", "GEOGRAPHY",
                    0.50, "Location changed across impossible physical travel distance within a short period."));
        }
        if (zScore > 3.0) {
            triggeredRules.add(String.format("STATISTICAL_ZSCORE_OUTLIER (Z=%.2f > 3.0σ)", zScore));
        }
        if (fAmount > 0.6) {
            triggeredRules.add(String.format("HEURISTIC_AMOUNT_ANOMALY (%.2f)", fAmount));
            if (riskFactors.stream().noneMatch(f -> "AMOUNT".equals(f.getFactorCategory()) || "BEHAVIORAL".equals(f.getFactorCategory()))) {
                riskFactors.add(new TransactionRiskFactor(tx.getTransactionId(), "HEURISTIC_AMOUNT_ANOMALY", "AMOUNT",
                        fAmount * 0.4, "Transaction amount deviates substantially from typical spending baselines."));
            }
        }
        if (fVelocity > 0.6) {
            triggeredRules.add(String.format("HEURISTIC_VELOCITY_SPIKE (%.2f)", fVelocity));
            riskFactors.add(new TransactionRiskFactor(tx.getTransactionId(), "HEURISTIC_VELOCITY_SPIKE", "VELOCITY",
                    fVelocity * 0.3, "Multiple rapid payment attempts were detected within a short time window."));
        }
        if (fLocation >= 0.70 && !impossibleTravel) {
            triggeredRules.add(String.format("HEURISTIC_LOCATION_ANOMALY (%.2f)", fLocation));
            if (riskFactors.stream().noneMatch(f -> "GEOGRAPHY".equals(f.getFactorCategory()))) {
                riskFactors.add(new TransactionRiskFactor(tx.getTransactionId(), "HEURISTIC_LOCATION_ANOMALY", "GEOGRAPHY",
                        fLocation * 0.35, "Transaction originated from an unfamiliar or high-risk geographic location (" + location + ")."));
            }
        }
        if (fDevice >= 0.70) {
            triggeredRules.add(String.format("HEURISTIC_UNRECOGNIZED_DEVICE (%.2f)", fDevice));
            if (riskFactors.stream().noneMatch(f -> "DEVICE".equals(f.getFactorCategory()))) {
                riskFactors.add(new TransactionRiskFactor(tx.getTransactionId(), "HEURISTIC_UNRECOGNIZED_DEVICE", "DEVICE",
                        fDevice * 0.3, "Unrecognized or untrusted device fingerprint detected."));
            }
        }
        if (fRail > 0.40) {
            triggeredRules.add(String.format("HEURISTIC_PAYMENT_RAIL_RISK (%.2f)", fRail));
            riskFactors.add(new TransactionRiskFactor(tx.getTransactionId(), "HEURISTIC_PAYMENT_RAIL_RISK", "PAYMENT_RAIL",
                    fRail * 0.3, "Payment verification details (such as CVV, checksum, or wire routing) showed elevated risk."));
        }
        if (graphResult != null && (graphResult.isMuleCandidate() || graphResult.isCyclicTransfer())) {
            triggeredRules.add(graphResult.getDiagnosticNote());
            breakdown.put("Graph Mule Topology", graphResult.getGraphRiskScore());
            riskFactors.add(new TransactionRiskFactor(tx.getTransactionId(), "MULE_NETWORK_ALERT", "GRAPH",
                    graphResult.getGraphRiskScore(), "Beneficiary account shows suspicious multi-source transfer concentration."));
        }

        // 10. Configurable 4-Tier Verdict Classification
        Transaction.Status status = RuleBasedEngine.classifyScore(compositeRisk, monitorThreshold, flagThreshold, blockThreshold);
        String explanation = switch (status) {
            case BLOCKED -> String.format("BLOCKED by Statistical Anomaly Heuristic (Score: %.1f%% >= %.1f%%). Factors: %s",
                    compositeRisk * 100.0, blockThreshold * 100.0,
                    triggeredRules.isEmpty() ? "Multivariate outlier" : String.join(", ", triggeredRules));
            case REVIEW -> String.format("UNDER REVIEW by Statistical Anomaly Heuristic (Score: %.1f%% >= %.1f%%). Factors: %s",
                    compositeRisk * 100.0, flagThreshold * 100.0,
                    triggeredRules.isEmpty() ? "Elevated deviation" : String.join(", ", triggeredRules));
            case MONITOR -> String.format("MONITORED by Statistical Anomaly Heuristic (Score: %.1f%% >= %.1f%%). Factors: %s",
                    compositeRisk * 100.0, monitorThreshold * 100.0,
                    triggeredRules.isEmpty() ? "Mild behavioral variance" : String.join(", ", triggeredRules));
            case APPROVED -> String.format("APPROVED by Statistical Anomaly Heuristic (Risk: %.1f%% < %.1f%%). Matches expected baseline.",
                    compositeRisk * 100.0, monitorThreshold * 100.0);
        };

        return new FraudEvaluationResult(compositeRisk, status, breakdown, triggeredRules, explanation, riskFactors);
    }

    private double sigmoid(double x) {
        return 1.0 / (1.0 + Math.exp(-x));
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private int getContextInt(Map<String, Object> context, String key) {
        if (context == null || !context.containsKey(key)) return 0;
        Object val = context.get(key);
        return (val instanceof Number) ? ((Number) val).intValue() : 0;
    }
}
