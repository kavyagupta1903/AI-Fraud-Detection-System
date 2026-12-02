package service;

import engine.EngineFactory;
import engine.FraudDetectionEngine;
import exception.FraudDetectionException;
import model.CreditCardTransaction;
import model.Transaction;
import model.UserBehaviorProfile;
import model.WireTransaction;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.Map;

/**
 * Phase 6 Admin Fraud Simulation Laboratory.
 * Executes completely isolated in-memory test scenarios using real detection engines
 * without writing synthetic records into production tables or polluting production metrics.
 */
public class SimulationLabService {

    public static class IsolatedSimulationResult {
        public final String scenarioName;
        public final Transaction syntheticTransaction;
        public final FraudDetectionEngine.FraudEvaluationResult evaluationResult;
        public final String engineUsed;
        public final long evaluationTimeMs;

        public IsolatedSimulationResult(String scenarioName, Transaction syntheticTransaction,
                                        FraudDetectionEngine.FraudEvaluationResult evaluationResult,
                                        String engineUsed, long evaluationTimeMs) {
            this.scenarioName = scenarioName;
            this.syntheticTransaction = syntheticTransaction;
            this.evaluationResult = evaluationResult;
            this.engineUsed = engineUsed;
            this.evaluationTimeMs = evaluationTimeMs;
        }

        public String getScenarioName() { return scenarioName; }
        public Transaction getSyntheticTransaction() { return syntheticTransaction; }
        public FraudDetectionEngine.FraudEvaluationResult getEvaluationResult() { return evaluationResult; }
        public String getEngineUsed() { return engineUsed; }
        public long getEvaluationTimeMs() { return evaluationTimeMs; }
    }

    public IsolatedSimulationResult runIsolatedScenario(String scenarioKey, String engineName)
            throws FraudDetectionException {
        String key = scenarioKey != null ? scenarioKey.trim().toUpperCase() : "NORMAL";
        FraudDetectionEngine engine = EngineFactory.getEngine(engineName);

        // Build clean baseline behavioral profile for simulated user ($20-$200 normal shopper)
        UserBehaviorProfile simulatedProfile = new UserBehaviorProfile(999L);
        simulatedProfile.setTxCount(12);
        simulatedProfile.setAvgAmount(110.0);
        simulatedProfile.setStdDevAmount(45.0);
        simulatedProfile.setMaxAmount(240.0);
        simulatedProfile.setCommonLocations("New York, US|Chicago, US");
        simulatedProfile.setCommonDevices("dev-fp-john-laptop");
        simulatedProfile.setPreferredTxType("CREDIT_CARD");
        simulatedProfile.setLastLocation("New York, US");
        simulatedProfile.setLastTxTimestamp(new Timestamp(System.currentTimeMillis() - 20L * 60L * 1000L)); // 20 mins ago

        Map<String, Object> ctx = new HashMap<>();
        ctx.put("simulationMode", Boolean.TRUE); // Strictly prevents DB/Metric mutation!
        ctx.put("behaviorProfile", simulatedProfile);
        ctx.put("knownLocations", simulatedProfile.getCommonLocations());
        ctx.put("recentTransactionCount", 0);
        ctx.put("velocity1mCount", 0);
        ctx.put("velocity5mCount", 0);
        ctx.put("velocity1hCount", 1);
        ctx.put("recentFailedCount", 0);
        ctx.put("recentAvgAmount", 110.0);
        ctx.put("deviceTrusted", Boolean.TRUE);

        Transaction tx;
        String label;

        switch (key) {
            case "HIGH_VALUE" -> {
                label = "High-Value Wire Escalation ($18,500)";
                tx = new WireTransaction("SIM-HIGHVAL-01", 999L, new BigDecimal("18500.00"), "USD",
                        "London, UK", "185.20.4.12", "dev-fp-john-laptop", "BUSINESS",
                        "Barclays Corporate", "ACC-INTL-8821", "BARCGB22", "Large Equipment Settlement");
            }
            case "UNUSUAL_GEO" -> {
                label = "Unusual High-Risk Geographic Corridor";
                tx = new WireTransaction("SIM-GEO-02", 999L, new BigDecimal("6200.00"), "USD",
                        "Lagos, NG", "102.89.23.44", "dev-fp-john-laptop", "BUSINESS",
                        "Zenith Offshore Bank", "ACC-NG-4490", "ZEIBNGLA", "Cross-Border Settlement");
                ctx.put("prevLocation", "New York, US");
                ctx.put("prevTimestamp", System.currentTimeMillis() - (24L * 3600L * 1000L)); // 24h ago (not impossible travel)
            }
            case "IMPOSSIBLE_TRAVEL" -> {
                label = "Impossible Travel Scenario (New York -> Lagos in 20 min)";
                tx = new CreditCardTransaction("SIM-TRAVEL-03", 999L, new BigDecimal("1950.00"), "USD",
                        "Lagos, NG", "102.89.40.12", "dev-fp-john-laptop", "ELECTRONICS",
                        "4242", "VISA", true, "10001");
                ctx.put("prevLocation", "New York, US");
                ctx.put("prevTimestamp", System.currentTimeMillis() - (20L * 60L * 1000L));
            }
            case "RAPID_SEQUENCE" -> {
                label = "Rapid Automated Velocity Sequence (5 Tx / 1 Min)";
                tx = new CreditCardTransaction("SIM-VEL-04", 999L, new BigDecimal("780.00"), "USD",
                        "New York, US", "192.168.1.10", "dev-fp-john-laptop", "RETAIL",
                        "4242", "VISA", true, "10001");
                ctx.put("velocity1mCount", 5);
                ctx.put("velocity5mCount", 7);
                ctx.put("recentTransactionCount", 7);
            }
            case "UNKNOWN_DEVICE" -> {
                label = "Unrecognized Spoofed Device & Browser";
                CreditCardTransaction cc = new CreditCardTransaction("SIM-DEV-05", 999L, new BigDecimal("3400.00"), "USD",
                        "New York, US", "45.88.12.9", "dev-fp-unknown-bot-linux", "ELECTRONICS",
                        "4242", "VISA", true, "10001");
                cc.setBrowserInfo("HeadlessChrome / Spoofed Agent");
                tx = cc;
                ctx.put("deviceTrusted", Boolean.FALSE);
            }
            case "REPEATED_FAILED" -> {
                label = "Repeated Failed Payment Attempts + Bad CVV";
                CreditCardTransaction cc = new CreditCardTransaction("SIM-FAIL-06", 999L, new BigDecimal("1400.00"), "USD",
                        "Miami, US", "72.14.88.10", "dev-fp-john-laptop", "CRYPTO",
                        "4003", "VISA", false, "00000");
                cc.setLuhnValid(false);
                cc.setCardTier("PREPAID");
                tx = cc;
                ctx.put("recentFailedCount", 4);
            }
            case "COMBINED_HIGH_RISK" -> {
                label = "Combined Multi-Vector Critical Fraud Attack";
                WireTransaction wt = new WireTransaction("SIM-CRIT-07", 999L, new BigDecimal("42000.00"), "USD",
                        "Lagos, NG", "185.220.101.9", "dev-fp-unknown-proxy", "BUSINESS",
                        "Apex Offshore Bank", "MULE-SYNDICATE-999", "APEX", "Urgent Offshore Sweep");
                wt.setBrowserInfo("Tor Exit / Headless Agent");
                tx = wt;
                ctx.put("prevLocation", "New York, US");
                ctx.put("prevTimestamp", System.currentTimeMillis() - (20L * 60L * 1000L));
                ctx.put("deviceTrusted", Boolean.FALSE);
                ctx.put("velocity1mCount", 3);
                ctx.put("recentTransactionCount", 5);
                ctx.put("recentFailedCount", 3);
            }
            default -> {
                label = "Normal Baseline Consumer Payment ($95 Retail)";
                CreditCardTransaction cc = new CreditCardTransaction("SIM-NORM-00", 999L, new BigDecimal("95.00"), "USD",
                        "New York, US", "192.168.1.10", "dev-fp-john-laptop", "RETAIL",
                        "4242", "VISA", true, "10001");
                cc.setBrowserInfo("Chrome 122 / Desktop");
                tx = cc;
                ctx.put("prevLocation", "New York, US");
            }
        }

        long start = System.currentTimeMillis();
        FraudDetectionEngine.FraudEvaluationResult result = engine.evaluate(tx, ctx);
        long elapsed = Math.max(1L, System.currentTimeMillis() - start);
        tx.setRiskScore(result.getRiskScore());
        tx.setStatus(result.getStatus());
        tx.setEvaluationNotes(result.getExplanation());
        tx.setDecisionEngine(engine.getEngineName());

        return new IsolatedSimulationResult(label, tx, result, engine.getEngineName(), elapsed);
    }
}
