package service;

import config.DBConnectionPool;
import dao.TransactionDAO;
import engine.EngineFactory;
import engine.FraudDetectionEngine;
import exception.DatabaseException;
import model.CreditCardTransaction;
import model.Transaction;
import model.WireTransaction;
import thread.TransactionQueue;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Enterprise Traffic & Attack Simulation Service.
 * Injects diversified payment workloads (legitimate domestic purchases, high-velocity bot bursts,
 * impossible travel takeovers, and syndicate mule wires) for demonstration, stress-testing, and benchmark telemetry.
 */
public class TrafficSimulationService {

    private static final Logger LOGGER = Logger.getLogger(TrafficSimulationService.class.getName());

    private final TransactionDAO transactionDAO;
    private final TransactionQueue queue;
    private final Random random = new Random();

    public TrafficSimulationService() {
        this.transactionDAO = new TransactionDAO(DBConnectionPool.getInstance());
        this.queue = TransactionQueue.getInstance();
    }

    public static class SimulationSummary implements Serializable {
        private static final long serialVersionUID = 1L;

        public final int totalGenerated;
        public final int approvedCount;
        public final int reviewCount;
        public final int blockedCount;
        public final double totalVolumeUSD;
        public final long executionTimeMs;

        public SimulationSummary(int totalGenerated, int approvedCount, int reviewCount, int blockedCount,
                                 double totalVolumeUSD, long executionTimeMs) {
            this.totalGenerated = totalGenerated;
            this.approvedCount = approvedCount;
            this.reviewCount = reviewCount;
            this.blockedCount = blockedCount;
            this.totalVolumeUSD = totalVolumeUSD;
            this.executionTimeMs = executionTimeMs;
        }
    }

    /**
     * Injects a balanced suite of legitimate and malicious transactions into the pipeline.
     *
     * @param batchSize Number of transactions to synthesize (typically 25 to 100)
     * @return SimulationSummary containing operational totals
     */
    public SimulationSummary generateAndProcessTraffic(int batchSize) throws DatabaseException {
        long start = System.currentTimeMillis();
        int approved = 0;
        int review = 0;
        int blocked = 0;
        double totalVolume = 0.0;

        FraudDetectionEngine engine = EngineFactory.getEngine("ML_ANOMALY");

        for (int i = 0; i < batchSize; i++) {
            Transaction tx;
            int scenario = i % 5;
            double amountVal;

            if (scenario == 0 || scenario == 1) {
                // Scenario 1 & 2: Legitimate Domestic Consumer Swipes (~40% of traffic)
                amountVal = 25.0 + random.nextDouble() * 150.0;
                String[] cities = {"New York, US", "Chicago, US", "San Francisco, US", "Miami, US", "Toronto, CA"};
                String city = cities[random.nextInt(cities.length)];

                CreditCardTransaction cc = new CreditCardTransaction(
                        "TX-SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                        2L,
                        BigDecimal.valueOf(Math.round(amountVal * 100.0) / 100.0),
                        "USD",
                        city,
                        "192.168.1." + (10 + random.nextInt(50)),
                        "dev-trusted-laptop-" + (i % 3),
                        "RETAIL",
                        "4242",
                        "VISA",
                        true,
                        "10001"
                );
                cc.setCardTier("CREDIT");
                cc.setLuhnValid(true);
                tx = cc;

            } else if (scenario == 2) {
                // Scenario 3: Supersonic Impossible Travel Takeover (~20% of traffic)
                amountVal = 3500.0 + random.nextDouble() * 4500.0;
                CreditCardTransaction cc = new CreditCardTransaction(
                        "TX-SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                        2L,
                        BigDecimal.valueOf(Math.round(amountVal * 100.0) / 100.0),
                        "USD",
                        "Tokyo, JP",
                        "133.242.18." + random.nextInt(250),
                        "dev-spoofed-browser-99",
                        "ELECTRONICS",
                        "4111",
                        "VISA",
                        true,
                        "90001"
                );
                cc.setCardTier("CREDIT");
                cc.setLuhnValid(true);
                tx = cc;

            } else if (scenario == 3) {
                // Scenario 4: Automated Card Velocity Spike & Bad Checksum (~20% of traffic)
                amountVal = 1200.0 + random.nextDouble() * 1800.0;
                CreditCardTransaction cc = new CreditCardTransaction(
                        "TX-SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                        2L,
                        BigDecimal.valueOf(Math.round(amountVal * 100.0) / 100.0),
                        "USD",
                        "Frankfurt, DE",
                        "185.220.101." + random.nextInt(250), // Known Tor Exit node range
                        "dev-fp-unknown-bot-" + random.nextInt(100),
                        "CRYPTO_TRANSFER",
                        "4003",
                        "VISA",
                        false, // Invalid CVV
                        "00000"
                );
                cc.setCardTier("PREPAID");
                cc.setLuhnValid(false); // Mathematical Checksum Forgery
                tx = cc;

            } else {
                // Scenario 5: High-Value Cross-Border Wire to Mule Ring (~20% of traffic)
                amountVal = 15000.0 + random.nextDouble() * 35000.0;
                String[] muleAccounts = {"MULE-BENEFICIARY-ALPHA", "MULE-BENEFICIARY-BETA"};
                String targetAccount = muleAccounts[random.nextInt(muleAccounts.length)];

                WireTransaction wire = new WireTransaction(
                        "TX-SIM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
                        2L,
                        BigDecimal.valueOf(Math.round(amountVal * 100.0) / 100.0),
                        "USD",
                        "Lagos, NG",
                        "102.89.23." + random.nextInt(200),
                        "dev-fp-unknown-mobile",
                        "OFFSHORE_CAPITAL",
                        "Apex International Bank",
                        targetAccount,
                        "APEXNG22",
                        "Confidential Consulting Settlement"
                );
                tx = wire;
            }

            totalVolume += tx.getAmount().doubleValue();

            // Prepare context
            Map<String, Object> context = new HashMap<>();
            context.put("recentTransactionCount", (scenario == 3) ? 6 : 1);
            if (scenario == 2) {
                context.put("prevLocation", "New York, US");
                context.put("prevTimestamp", System.currentTimeMillis() - 1800000L); // 30 mins ago
            }

            try {
                FraudDetectionEngine.FraudEvaluationResult eval = engine.evaluate(tx, context);
                tx.setRiskScore(eval.getRiskScore());
                tx.setStatus(eval.getStatus());
                tx.setEvaluationNotes(String.join(" | ", eval.getTriggeredRules()));
                tx.setDecisionEngine(engine.getEngineName());

                // Persist directly to ledger
                transactionDAO.save(tx);
                queue.recordEvaluationResult(eval.getStatus(), eval.getRiskScore(), tx.getAmount());

                if (eval.getStatus() == Transaction.Status.APPROVED) {
                    approved++;
                } else if (eval.getStatus() == Transaction.Status.REVIEW) {
                    review++;
                } else {
                    blocked++;
                }
            } catch (Exception e) {
                LOGGER.warning("Failed evaluating synthetic transaction: " + e.getMessage());
            }
        }

        long elapsed = System.currentTimeMillis() - start;
        return new SimulationSummary(batchSize, approved, review, blocked, totalVolume, elapsed);
    }
}
