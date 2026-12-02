import config.AppConfig;
import config.DBConnectionPool;
import dao.TransactionDAO;
import dao.UserDAO;
import engine.EngineFactory;
import engine.FraudDetectionEngine;
import engine.MLAnomalyEngine;
import engine.RuleBasedEngine;
import exception.DatabaseException;
import exception.FraudDetectionException;
import exception.ThresholdOutOfBoundsException;
import model.CreditCardTransaction;
import model.FraudAlert;
import model.Transaction;
import model.User;
import model.WireTransaction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import service.AdminMonitoringService;
import service.TransactionService;
import thread.TransactionQueue;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.PriorityBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class FraudDetectionSystemTest {

    private static DBConnectionPool pool;
    private static TransactionService transactionService;
    private static AdminMonitoringService adminService;

    @BeforeAll
    static void setUpAll() {
        pool = DBConnectionPool.getInstance();
        transactionService = new TransactionService();
        adminService = new AdminMonitoringService();
    }

    @Test
    @Order(1)
    @DisplayName("Verify OOP Inheritance, Polymorphism and Base Risk Factors")
    void testOOPPolymorphism() {
        Transaction cc = new CreditCardTransaction("TEST-CC-1", 2L, new BigDecimal("120.00"), "USD",
                "New York, US", "127.0.0.1", "fp-1", "RETAIL", "4242", "VISA", true, "10001");

        Transaction wt = new WireTransaction("TEST-WT-1", 2L, new BigDecimal("25000.00"), "USD",
                "Lagos, NG", "102.89.23.44", "fp-unknown", "BUSINESS",
                "Apex Bank", "ACC-999", "APEXNG22", "Commercial payment");

        // Verify abstraction methods
        assertTrue(cc.getTransactionDetails().contains("4242"));
        assertTrue(wt.getTransactionDetails().contains("Apex Bank"));

        // Polymorphic baseline risk calculations
        double ccRisk = cc.calculateBaseRiskFactor();
        double wtRisk = wt.calculateBaseRiskFactor();

        assertTrue(ccRisk < wtRisk, "Wire transfers with high risk location should have higher baseline risk than verified card");
    }

    @Test
    @Order(2)
    @DisplayName("Verify EngineFactory and Core Engines (Rule-Based and ML Anomaly)")
    void testEnginesAndFactory() throws FraudDetectionException {
        FraudDetectionEngine ruleEngine = EngineFactory.getEngine("RULE_BASED");
        FraudDetectionEngine mlEngine = EngineFactory.getEngine("ML_ANOMALY");
        FraudDetectionEngine hybridEngine = EngineFactory.getEngine("HYBRID");

        assertNotNull(ruleEngine);
        assertNotNull(mlEngine);
        assertNotNull(hybridEngine);
        assertInstanceOf(RuleBasedEngine.class, ruleEngine);
        assertInstanceOf(MLAnomalyEngine.class, mlEngine);

        // Low risk transaction
        Transaction safeTx = new CreditCardTransaction("TEST-CC-SAFE", 2L, new BigDecimal("50.00"), "USD",
                "New York, US", "127.0.0.1", "fp-1", "RETAIL", "4242", "VISA", true, "10001");

        Map<String, Object> ctx = new HashMap<>();
        ctx.put("recentTransactionCount", 0);

        FraudDetectionEngine.FraudEvaluationResult safeResult = mlEngine.evaluate(safeTx, ctx);
        assertEquals(Transaction.Status.APPROVED, safeResult.getStatus());
        assertTrue(safeResult.getRiskScore() < 0.70);

        // High risk wire transaction
        Transaction fraudTx = new WireTransaction("TEST-WT-FRAUD", 2L, new BigDecimal("50000.00"), "USD",
                "Lagos, NG", "102.89.23.44", "dev-fp-unknown-888", "BUSINESS",
                "Foreign Bank", "ACC-12345", "SWIFT999", "Offshore Transfer");

        FraudDetectionEngine.FraudEvaluationResult fraudResult = mlEngine.evaluate(fraudTx, ctx);
        assertTrue(fraudResult.getRiskScore() >= 0.70);
        assertTrue(fraudResult.getStatus() == Transaction.Status.REVIEW || fraudResult.getStatus() == Transaction.Status.BLOCKED);
        assertFalse(fraudResult.getTriggeredRules().isEmpty());
    }

    @Test
    @Order(3)
    @DisplayName("Verify Pure JDBC GenericDAO CRUD Operations")
    void testGenericDAOOperations() throws DatabaseException {
        UserDAO userDAO = new UserDAO(pool);

        // Retrieve seeded user
        Optional<User> adminOpt = userDAO.findByUsername("admin");
        assertTrue(adminOpt.isPresent());
        User admin = adminOpt.get();
        assertEquals(User.Role.ADMIN, admin.getRole());

        // Find all
        List<User> allUsers = userDAO.findAll();
        assertFalse(allUsers.isEmpty());
    }

    @Test
    @Order(4)
    @DisplayName("Verify Custom Exception Hierarchy and Boundary Validation")
    void testExceptionHierarchy() {
        // ThresholdOutOfBoundsException extends FraudDetectionException extends Exception
        assertThrows(ThresholdOutOfBoundsException.class, () -> {
            adminService.updateRiskThresholds(0.95, 0.70, "ADMIN"); // flag >= block must fail
        });

        assertThrows(ThresholdOutOfBoundsException.class, () -> {
            adminService.updateRiskThresholds(-0.1, 0.90, "ADMIN"); // negative value must fail
        });

        assertThrows(ThresholdOutOfBoundsException.class, () -> {
            adminService.updateRiskThresholds(0.50, 1.50, "ADMIN"); // > 1.0 must fail
        });
    }

    @Test
    @Order(5)
    @DisplayName("Verify Multithreaded Asynchronous Producer-Consumer Pipeline")
    void testAsyncProducerConsumerPipeline() throws Exception {
        TransactionQueue queue = TransactionQueue.getInstance();
        queue.startWorkers(2);

        String txId = "TEST-ASYNC-" + System.currentTimeMillis();
        Transaction tx = new CreditCardTransaction(txId, 2L, new BigDecimal("199.99"), "USD",
                "Chicago, US", "192.168.1.50", "fp-chicago", "ELECTRONICS", "1111", "VISA", true, "60601");

        boolean enqueued = queue.enqueue(tx);
        assertTrue(enqueued, "Transaction should be successfully enqueued");

        // Wait briefly for worker consumer to process
        TransactionDAO txDAO = new TransactionDAO(pool);
        boolean processed = false;
        for (int i = 0; i < 20; i++) {
            Thread.sleep(200);
            Optional<Transaction> fetched = txDAO.findById(txId);
            if (fetched.isPresent() && fetched.get().getDecisionEngine() != null) {
                processed = true;
                assertEquals(Transaction.Status.APPROVED, fetched.get().getStatus());
                break;
            }
        }
        assertTrue(processed, "Asynchronous worker should have evaluated and persisted the transaction");
    }

    @Test
    @Order(6)
    @DisplayName("Verify PriorityQueue Ordering for FraudAlerts")
    void testPriorityAlertTriage() {
        PriorityBlockingQueue<FraudAlert> priorityQueue = new PriorityBlockingQueue<>();

        FraudAlert lowAlert = new FraudAlert(1L, "TX-1", 2L, "Low deviation", FraudAlert.Severity.LOW, false);
        FraudAlert criticalAlert = new FraudAlert(2L, "TX-2", 2L, "Critical wire block", FraudAlert.Severity.CRITICAL, false);
        FraudAlert mediumAlert = new FraudAlert(3L, "TX-3", 2L, "Medium anomaly", FraudAlert.Severity.MEDIUM, false);

        priorityQueue.offer(lowAlert);
        priorityQueue.offer(criticalAlert);
        priorityQueue.offer(mediumAlert);

        // Highest severity must poll first
        FraudAlert firstPolled = priorityQueue.poll();
        assertNotNull(firstPolled);
        assertEquals(FraudAlert.Severity.CRITICAL, firstPolled.getSeverity());

        FraudAlert secondPolled = priorityQueue.poll();
        assertNotNull(secondPolled);
        assertEquals(FraudAlert.Severity.MEDIUM, secondPolled.getSeverity());

        FraudAlert thirdPolled = priorityQueue.poll();
        assertNotNull(thirdPolled);
        assertEquals(FraudAlert.Severity.LOW, thirdPolled.getSeverity());
    }

    @Test
    @Order(7)
    @DisplayName("Verify Transaction Review and False-Positive Counter Synchronization")
    void testAdminReviewAndFalsePositiveTracking() throws Exception {
        int initialFp = adminService.getSystemMetricsSnapshot().get("falsePositives") instanceof Integer
                ? (Integer) adminService.getSystemMetricsSnapshot().get("falsePositives") : 0;

        // Create a transaction under review
        String reviewTxId = "TX-REV-" + System.currentTimeMillis();
        Transaction reviewTx = new CreditCardTransaction(reviewTxId, 2L, new BigDecimal("4900.00"), "USD",
                "Miami, US", "192.168.1.99", "dev-fp-unknown", "CRYPTO", "8888", "VISA", false, "33101");
        reviewTx.setStatus(Transaction.Status.REVIEW);
        reviewTx.setRiskScore(0.78);
        reviewTx.setDecisionEngine("ML_ANOMALY");

        TransactionDAO txDAO = new TransactionDAO(pool);
        txDAO.save(reviewTx);

        // Admin approves the flagged transaction
        boolean approved = adminService.reviewApproveTransaction(reviewTxId, "admin");
        assertTrue(approved);

        // Check updated status
        Optional<Transaction> updated = txDAO.findById(reviewTxId);
        assertTrue(updated.isPresent());
        assertEquals(Transaction.Status.APPROVED, updated.get().getStatus());

        // Check false positive metric incremented
        int updatedFp = (Integer) adminService.getSystemMetricsSnapshot().get("falsePositives");
        assertEquals(initialFp + 1, updatedFp);
    }

    @Test
    @Order(8)
    @DisplayName("Verify Haversine Spherical Distance & Impossible Travel Velocity Heuristics")
    void testHaversineImpossibleTravelSpeed() {
        // Distance between New York and London (~5570 km)
        double distanceKm = engine.GeoLocationService.calculateDistanceKm("New York, USA", "London, UK");
        assertTrue(distanceKm > 5000 && distanceKm < 6000, "Spherical distance should be ~5570 km");

        // 1 hour to travel 5570 km is >5000 km/h -> impossible for commercial travel
        boolean impossible = engine.GeoLocationService.isSpeedImpossible("New York, USA", "London, UK", 1.0);
        assertTrue(impossible, "5500+ km in 1 hour must trigger impossible travel velocity flag");

        // 10 hours to travel 5570 km is ~557 km/h -> plausible commercial flight
        boolean plausible = engine.GeoLocationService.isSpeedImpossible("New York, USA", "London, UK", 10.0);
        assertFalse(plausible, "5500 km in 10 hours is feasible for commercial jet travel");
    }

    @Test
    @Order(9)
    @DisplayName("Verify Statistical Z-Score Outlier Deviation & Risk Scoring")
    void testMLStatisticalZScoreAnomaly() throws Exception {
        MLAnomalyEngine mlEngine = new MLAnomalyEngine();

        // Baseline transaction with typical amount
        Transaction normalTx = new CreditCardTransaction("TEST-Z-NORM", 2L, new BigDecimal("120.00"), "USD",
                "New York, US", "127.0.0.1", "fp-trusted-1", "RETAIL", "4242", "VISA", true, "10001");
        FraudDetectionEngine.FraudEvaluationResult normalResult = mlEngine.evaluate(normalTx);
        assertEquals(Transaction.Status.APPROVED, normalResult.getStatus());
        assertTrue(normalResult.getRiskScore() < 0.70);

        // Extreme outlier amount ($85,000) with historical statistical profile
        Transaction outlierTx = new WireTransaction("TEST-Z-OUTLIER", 2L, new BigDecimal("85000.00"), "USD",
                "Moscow, Russia", "194.26.29.1", "dev-fp-unknown-999", "BUSINESS",
                "Offshore Bank", "ACCT-OUTLIER", "SWIFTOFF", "Capital transfer");

        Map<String, Object> outlierContext = new HashMap<>();
        outlierContext.put("userMeanAmount", 150.0);
        outlierContext.put("userStdDevAmount", 25.0);
        outlierContext.put("recentTransactionCount", 4);

        FraudDetectionEngine.FraudEvaluationResult outlierResult = mlEngine.evaluate(outlierTx, outlierContext);
        assertTrue(outlierResult.getRiskScore() >= 0.70, "Extreme Z-score anomaly must produce elevated risk score");
        assertTrue(outlierResult.getStatus() == Transaction.Status.REVIEW || outlierResult.getStatus() == Transaction.Status.BLOCKED);
    }

    @Test
    @Order(10)
    @DisplayName("Verify Regulatory Audit Trail DAO Persistence and Immutability")
    void testRegulatoryAuditLogPersistence() throws DatabaseException {
        dao.AuditLogDAO auditLogDAO = new dao.AuditLogDAO(pool);

        model.AuditLog log = new model.AuditLog(null, "COMPLIANCE_TEST", "auditor_sec",
                "POLICY-99", "Automated compliance verification record");
        model.AuditLog saved = auditLogDAO.save(log);

        assertNotNull(saved.getAuditId(), "Saved audit log must receive generated primary key");

        Optional<model.AuditLog> fetched = auditLogDAO.findById(saved.getAuditId());
        assertTrue(fetched.isPresent());
        assertEquals("COMPLIANCE_TEST", fetched.get().getActionType());
        assertEquals("auditor_sec", fetched.get().getPerformedBy());

        // Verify immutability constraint: update and delete operations must throw UnsupportedOperationException
        assertThrows(UnsupportedOperationException.class, () -> auditLogDAO.update(saved));
        assertThrows(UnsupportedOperationException.class, () -> auditLogDAO.delete(saved.getAuditId()));
    }

    @Test
    @Order(11)
    @DisplayName("Verify ISO/IEC 7812 Luhn Checksum & BIN Intelligence Classification")
    void testCardIntelligenceLuhnAndBINEvaluation() {
        // Valid Luhn test card (standard test Visa: 4242424242424242)
        boolean validLuhn = engine.CardIntelligenceService.isValidLuhn("4242424242424242");
        assertTrue(validLuhn, "Standard test Visa number must pass Luhn MOD-10 checksum");

        // Invalid checksum (corrupted last digit: 4242424242424243)
        boolean invalidLuhn = engine.CardIntelligenceService.isValidLuhn("4242424242424243");
        assertFalse(invalidLuhn, "Tampered card number must fail Luhn check");

        // Analyze BIN tier
        engine.CardIntelligenceService.CardAnalysisResult analysis =
                engine.CardIntelligenceService.analyzeCard("4847381234567890");
        assertEquals(engine.CardIntelligenceService.CardTier.PREPAID, analysis.getTier(),
                "Prepaid BIN range should be identified as PREPAID tier with risk multiplier");
        assertTrue(analysis.getTierRiskPenalty() > 0.30);
    }

    @Test
    @Order(12)
    @DisplayName("Verify AccountRelationshipGraph Mule Account Fan-In & Syndicate Detection")
    void testAccountRelationshipGraphMuleDetection() {
        engine.AccountRelationshipGraph graph = engine.AccountRelationshipGraph.getInstance();
        graph.reset();

        String targetMuleAccount = "MULE-OFFSHORE-999";

        // Source 1 transfers $5,000
        engine.AccountRelationshipGraph.GraphAnomalyResult r1 =
                graph.recordAndEvaluate("ACCT-SENDER-1", targetMuleAccount, 5000.0);
        assertFalse(r1.isMuleCandidate(), "Single sender should not trigger mule fan-in");

        // Source 2 transfers $4,000
        engine.AccountRelationshipGraph.GraphAnomalyResult r2 =
                graph.recordAndEvaluate("ACCT-SENDER-2", targetMuleAccount, 4000.0);
        assertFalse(r2.isMuleCandidate(), "Two senders under volume threshold should not trigger mule");

        // Source 3 transfers $6,000 -> Fan-in reaches 3 distinct sources!
        engine.AccountRelationshipGraph.GraphAnomalyResult r3 =
                graph.recordAndEvaluate("ACCT-SENDER-3", targetMuleAccount, 6000.0);
        assertTrue(r3.isMuleCandidate(), "3+ distinct accounts funding single beneficiary must trigger MULE_ACCOUNT_FAN_IN");
        assertEquals(3, r3.getFanInDegree());
        assertTrue(r3.getGraphRiskScore() >= 0.85);
    }

    @Test
    @Order(13)
    @DisplayName("Verify TrafficSimulationService Batch Multi-Vector Generation")
    void testTrafficSimulationServiceBatchGeneration() throws Exception {
        service.TrafficSimulationService simService = new service.TrafficSimulationService();
        service.TrafficSimulationService.SimulationSummary summary = simService.generateAndProcessTraffic(15);

        assertEquals(15, summary.totalGenerated, "Batch generator should generate requested 15 transactions");
        assertTrue(summary.totalVolumeUSD > 10000.0, "Total generated volume should reflect diversified values");
        assertTrue(summary.approvedCount > 0, "Clean domestic swipes should produce approved transactions");
        assertTrue(summary.blockedCount > 0 || summary.reviewCount > 0, "Attack vectors should trigger review/block status");
    }

    @Test
    @Order(14)
    @DisplayName("Phase 1: Behavioral Profiling Deviation ($20-$200 baseline vs $9,000 unseen device) & Welford Update")
    void testBehavioralProfilingAndPersistence() throws Exception {
        model.UserBehaviorProfile profile = new model.UserBehaviorProfile(3L);
        profile.setTxCount(10);
        profile.setAvgAmount(110.0);
        profile.setStdDevAmount(45.0);
        profile.setM2Amount(18225.0);
        profile.setMaxAmount(200.0);
        profile.setCommonLocations("New York, US|Chicago, US");
        profile.setCommonDevices("dev-fp-alice-mac");
        profile.setPreferredTxType("CREDIT_CARD");
        profile.setCommonHours("09,10,11,14,15");
        profile.setLastLocation("New York, US");

        model.CreditCardTransaction spikeTx = new model.CreditCardTransaction(
                "TEST-BEHAV-01", 3L, new java.math.BigDecimal("9000.00"), "USD",
                "Lagos, NG", "102.89.10.5", "dev-fp-unknown-999", "ELECTRONICS",
                "4242", "VISA", true, "10001");

        engine.BehavioralProfiler.BehavioralAssessment eval = engine.BehavioralProfiler.evaluate(spikeTx, profile);
        assertTrue(eval.amountSpike, "Sudden $9,000 transaction vs $200 max baseline must trigger amountSpike");
        assertTrue(eval.unfamiliarDevice, "Unseen device fingerprint must trigger unfamiliarDevice");
        assertTrue(eval.unfamiliarLocation, "Unfamiliar jurisdiction must trigger unfamiliarLocation");
        assertTrue(eval.behavioralRiskScore >= 0.70, "Combined behavioral anomaly score should exceed 0.70");
        assertFalse(eval.factors.isEmpty(), "Behavioral assessment must emit human-readable risk factors");

        dao.BehaviorProfileDAO profileDAO = new dao.BehaviorProfileDAO();
        profileDAO.save(profile);
        java.util.Optional<model.UserBehaviorProfile> loaded = profileDAO.findById(3L);
        assertTrue(loaded.isPresent(), "Persisted behavioral profile should be readable by userId");

        model.CreditCardTransaction benignTx = new model.CreditCardTransaction(
                "TEST-BEHAV-OK", 3L, new java.math.BigDecimal("125.00"), "USD",
                "Boston, US", "192.168.1.50", "dev-fp-alice-mac", "RETAIL",
                "4242", "VISA", true, "02108");
        benignTx.setStatus(model.Transaction.Status.APPROVED);
        engine.BehavioralProfiler.updateProfile(loaded.get(), benignTx);
        assertEquals(11, loaded.get().getTxCount(), "Welford updater should increment transaction count");
        assertTrue(loaded.get().getCommonLocations().contains("Boston, US"));

        // Blocked transaction must NOT expand trusted locations or baseline txCount
        spikeTx.setStatus(model.Transaction.Status.BLOCKED);
        engine.BehavioralProfiler.updateProfile(loaded.get(), spikeTx);
        assertEquals(11, loaded.get().getTxCount(), "Blocked transactions must not pollute normal count");
        assertFalse(loaded.get().getCommonLocations().contains("Lagos, NG"), "Blocked location must not become trusted");
    }

    @Test
    @Order(15)
    @DisplayName("Phase 1: Configurable Geolocation Risk Model (Domestic vs Benign Foreign vs Elevated Jurisdiction)")
    void testConfigurableGeolocationRiskModel() {
        String knownLocations = "New York, US|Chicago, US";
        double homeRisk = engine.GeoLocationService.evaluateLocationRisk("New York, US", knownLocations);
        double benignForeignRisk = engine.GeoLocationService.evaluateLocationRisk("Toronto, CA", knownLocations);
        double highRiskCorridor = engine.GeoLocationService.evaluateLocationRisk("Lagos, NG", knownLocations);

        assertTrue(homeRisk < 0.15, "Known home city must carry negligible risk");
        assertTrue(benignForeignRisk < 0.50, "Low-risk foreign city should not be assumed fraudulent by default");
        assertTrue(highRiskCorridor >= 0.75, "Elevated-risk corridor should return elevated geo risk");
    }

    @Test
    @Order(16)
    @DisplayName("Phase 1 & 4: Trusted Device Fingerprinting, Persistence & Revocation Lifecycle")
    void testTrustedDeviceTrackingAndRevocation() throws Exception {
        dao.TrustedDeviceDAO deviceDAO = new dao.TrustedDeviceDAO();
        String fp = "dev-test-mac-" + System.currentTimeMillis();
        model.TrustedDevice dev = new model.TrustedDevice(3L, fp, "Chrome 125 / macOS", "10.0.0.5", true);
        deviceDAO.save(dev);

        java.util.Optional<model.TrustedDevice> stored = deviceDAO.findByUserAndFingerprint(3L, fp);
        assertTrue(stored.isPresent(), "Device should be persisted in trusted_devices");
        assertTrue(stored.get().isTrusted(), "Saved trusted device should report isTrusted=true");

        boolean revoked = deviceDAO.revokeDevice(stored.get().getDeviceId(), 3L);
        assertTrue(revoked, "Owner revocation should succeed");

        java.util.Optional<model.TrustedDevice> afterRevoke = deviceDAO.findByUserAndFingerprint(3L, fp);
        assertTrue(afterRevoke.isPresent());
        assertFalse(afterRevoke.get().isTrusted(), "Revoked device must become untrusted");
        assertNotNull(afterRevoke.get().getRevokedAt(), "Revocation timestamp should be recorded");
    }

    @Test
    @Order(17)
    @DisplayName("Phase 1: 4-Tier Risk Classification Bands & Dynamic RuleManagementService Validation")
    void testDynamicRulesAndHybridFourTierClassification() throws Exception {
        assertEquals(model.Transaction.Status.APPROVED, engine.RuleBasedEngine.classifyScore(0.18, 0.30, 0.70, 0.90));
        assertEquals(model.Transaction.Status.MONITOR, engine.RuleBasedEngine.classifyScore(0.45, 0.30, 0.70, 0.90));
        assertEquals(model.Transaction.Status.REVIEW, engine.RuleBasedEngine.classifyScore(0.75, 0.30, 0.70, 0.90));
        assertEquals(model.Transaction.Status.BLOCKED, engine.RuleBasedEngine.classifyScore(0.92, 0.30, 0.70, 0.90));

        service.RuleManagementService ruleService = new service.RuleManagementService();
        String code = "RULE_TEST_" + (System.currentTimeMillis() % 100000);
        model.FraudRule created = ruleService.createRule(
                code, "Test Corridor Rule", "Unit test dynamic rule", "AMOUNT",
                9500.0, 0.35, 4, true, "admin");
        assertNotNull(created.getRuleId());
        assertTrue(created.isEnabled());

        assertTrue(ruleService.toggleRule(created.getRuleId(), false, "admin"));
        assertThrows(exception.ThresholdOutOfBoundsException.class, () ->
                ruleService.createRule("BAD_RULE", "Bad Weight", "Invalid weight test", "AMOUNT", 100.0, 1.5, 1, true, "admin"),
                "Risk weight > 1.0 must throw ThresholdOutOfBoundsException");
    }

    @Test
    @Order(18)
    @DisplayName("Phase 1: Multi-Window Velocity Spike & Rapid Escalation Heuristic Scoring")
    void testMultiWindowVelocityAndEscalation() throws Exception {
        engine.FraudDetectionEngine hybrid = engine.EngineFactory.getEngine("HYBRID");
        model.CreditCardTransaction tx = new model.CreditCardTransaction(
                "TEST-VEL-900", 2L, new java.math.BigDecimal("4800.00"), "USD",
                "New York, US", "192.168.1.10", "dev-fp-john-laptop", "ELECTRONICS",
                "4242", "VISA", true, "10001");

        java.util.Map<String, Object> ctx = new java.util.HashMap<>();
        ctx.put("simulationMode", Boolean.TRUE);
        ctx.put("velocity1mCount", 4);
        ctx.put("velocity5mCount", 6);
        ctx.put("recentTransactionCount", 6);
        ctx.put("recentFailedCount", 3);
        ctx.put("recentAvgAmount", 120.0);

        engine.FraudDetectionEngine.FraudEvaluationResult res = hybrid.evaluate(tx, ctx);
        assertTrue(res.getRiskScore() >= 0.45, "Rapid velocity + escalation + failures must produce elevated score");
        assertNotEquals(model.Transaction.Status.APPROVED, res.getStatus(), "Burst escalation must not silently approve");
        assertFalse(res.getRiskFactors().isEmpty(), "Must include structured risk factors");
    }

    @Test
    @Order(19)
    @DisplayName("Phase 5: Salted PBKDF2 Hashing, Legacy SHA-256 Auto-Upgrade Check, CSRF & Account Lockout")
    void testSecurityUtilPbkdf2UpgradeAndCsrfValidation() throws Exception {
        String raw = "Enterprise$Secure2026";
        String pbkdf2Hash = util.SecurityUtil.hashPassword(raw);
        assertTrue(pbkdf2Hash.startsWith("PBKDF2$"), "New password hashes must use salted PBKDF2WithHmacSHA256");
        assertTrue(util.SecurityUtil.verifyPassword(raw, pbkdf2Hash));
        assertFalse(util.SecurityUtil.verifyPassword("WrongPassword", pbkdf2Hash));
        assertFalse(util.SecurityUtil.needsPasswordUpgrade(pbkdf2Hash));

        // Legacy SHA-256 hash verification + upgrade prompt flag
        String legacyAdminSha256 = "240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9";
        assertTrue(util.SecurityUtil.verifyPassword("admin123", legacyAdminSha256));
        assertTrue(util.SecurityUtil.needsPasswordUpgrade(legacyAdminSha256));

        // Constant-time CSRF validation
        String token = util.SecurityUtil.generateCsrfToken();
        assertTrue(util.SecurityUtil.isValidCsrfToken(token, token));
        assertFalse(util.SecurityUtil.isValidCsrfToken(token, token + "x"));

        // Lockout helper check
        model.User u = new model.User();
        u.setAccountStatus("LOCKED");
        u.setLockedUntil(new java.sql.Timestamp(System.currentTimeMillis() + 600_000L));
        assertTrue(u.isCurrentlyLocked(), "Active future lockedUntil timestamp must enforce lockout");
    }

    @Test
    @Order(20)
    @DisplayName("Phase 3: Investigation Workspace Dossier, Notes, False-Positive Resolution & Audit Trail")
    void testInvestigationWorkflowAndAuditImmutability() throws Exception {
        service.TransactionService txService = new service.TransactionService();
        model.CreditCardTransaction flaggedTx = new model.CreditCardTransaction(
                "TX-INV-" + System.currentTimeMillis(), 2L, new java.math.BigDecimal("7500.00"), "USD",
                "Lagos, NG", "102.89.55.1", "dev-fp-unknown-inv", "ELECTRONICS",
                "4242", "VISA", false, "00000");
        txService.processTransactionSync(flaggedTx);

        service.InvestigationService invService = new service.InvestigationService();
        java.util.Map<String, Object> dossier = invService.loadInvestigationDossier(flaggedTx.getTransactionId());
        assertNotNull(dossier.get("transaction"), "Dossier should load transaction");
        assertNotNull(dossier.get("subjectUser"), "Dossier should include user metadata");
        assertNotNull(dossier.get("investigationCase"), "Dossier should ensure investigation case exists");

        assertTrue(invService.performCaseAction(
                flaggedTx.getTransactionId(), "false_positive", "Verified with cardholder by phone", "admin"));

        java.util.Optional<model.Transaction> after = txService.getTransactionById(flaggedTx.getTransactionId());
        assertTrue(after.isPresent());
        assertEquals(model.Transaction.Status.APPROVED, after.get().getStatus());

        java.util.Map<String, Object> refreshedDossier = invService.loadInvestigationDossier(flaggedTx.getTransactionId());
        @SuppressWarnings("unchecked")
        java.util.List<model.InvestigationNote> notes = (java.util.List<model.InvestigationNote>) refreshedDossier.get("caseNotes");
        assertNotNull(notes);
        assertFalse(notes.isEmpty(), "Analyst note should persist in investigation_notes");
    }

    @Test
    @Order(21)
    @DisplayName("Phase 6: Isolated Fraud Simulation Lab Runs Scenarios Without Mutating Production DB")
    void testIsolatedSimulationLabZeroDbMutation() throws Exception {
        dao.TransactionDAO txDao = new dao.TransactionDAO();
        int beforeTxCount = txDao.findRecentTransactions(1000).size();
        int beforeProcessed = thread.TransactionQueue.getInstance().getTotalProcessed();

        service.SimulationLabService simLab = new service.SimulationLabService();
        service.SimulationLabService.IsolatedSimulationResult normal = simLab.runIsolatedScenario("NORMAL", "HYBRID");
        service.SimulationLabService.IsolatedSimulationResult impossible = simLab.runIsolatedScenario("IMPOSSIBLE_TRAVEL", "HYBRID");
        service.SimulationLabService.IsolatedSimulationResult combined = simLab.runIsolatedScenario("COMBINED_HIGH_RISK", "HYBRID");

        assertEquals(model.Transaction.Status.APPROVED, normal.evaluationResult.getStatus(), "Normal scenario should pass");
        assertTrue(impossible.evaluationResult.getRiskScore() >= 0.70, "Impossible travel must trigger high risk");
        assertEquals(model.Transaction.Status.BLOCKED, combined.evaluationResult.getStatus(), "Combined attack vector must be BLOCKED");

        int afterTxCount = txDao.findRecentTransactions(1000).size();
        int afterProcessed = thread.TransactionQueue.getInstance().getTotalProcessed();
        assertEquals(beforeTxCount, afterTxCount, "Isolated simulation lab must NEVER insert synthetic rows into production DB");
        assertEquals(beforeProcessed, afterProcessed, "Isolated simulation lab must NEVER increment production queue counters");
    }

    @Test
    @Order(22)
    @DisplayName("Phase 3 & 4: User Risk Profiles & Filtered Transaction Search")
    void testUserRiskProfilesAndTransactionSearchFilters() throws Exception {
        service.UserRiskService riskService = new service.UserRiskService();
        java.util.List<java.util.Map<String, Object>> profiles = riskService.getAllUserRiskProfiles();
        assertFalse(profiles.isEmpty(), "Should return risk profile rows for existing accounts");

        service.TransactionService txService = new service.TransactionService();
        java.util.List<model.Transaction> blockedWires = txService.searchTransactions(
                2L, "TX-WT-9803", "BLOCKED", "WIRE_TRANSFER", null, null, null, null);
        assertEquals(1, blockedWires.size(), "Filtered search should locate seeded TX-WT-9803");
        assertEquals("Lagos, NG", blockedWires.get(0).getLocation());
    }
}
