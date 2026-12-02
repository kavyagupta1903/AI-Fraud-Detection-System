package service;

import config.AppConfig;
import config.DBConnectionPool;
import dao.BehaviorProfileDAO;
import dao.FraudAlertDAO;
import dao.InvestigationCaseDAO;
import dao.SecurityNotificationDAO;
import dao.TransactionDAO;
import dao.TransactionRiskFactorDAO;
import dao.TrustedDeviceDAO;
import engine.BehavioralProfiler;
import engine.EngineFactory;
import engine.FraudDetectionEngine;
import exception.DatabaseException;
import exception.FraudDetectionException;
import model.CreditCardTransaction;
import model.FraudAlert;
import model.InvestigationCase;
import model.SecurityNotification;
import model.Transaction;
import model.TrustedDevice;
import model.UserBehaviorProfile;
import model.WireTransaction;
import thread.TransactionQueue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;

/**
 * Service orchestrating financial transaction lifecycle, rich behavioral/device/velocity
 * context enrichment, synchronous direct evaluations, and asynchronous pipeline dispatch.
 */
public class TransactionService {

    private static final Logger LOGGER = Logger.getLogger(TransactionService.class.getName());

    private final TransactionDAO transactionDAO;
    private final FraudAlertDAO alertDAO;
    private final BehaviorProfileDAO profileDAO;
    private final TrustedDeviceDAO deviceDAO;
    private final TransactionRiskFactorDAO riskFactorDAO;
    private final InvestigationCaseDAO caseDAO;
    private final SecurityNotificationDAO notificationDAO;
    private final UserRiskService userRiskService;
    private final TransactionQueue queue;
    private final DBConnectionPool pool;

    public TransactionService() {
        this.pool = DBConnectionPool.getInstance();
        this.transactionDAO = new TransactionDAO(pool);
        this.alertDAO = new FraudAlertDAO(pool);
        this.profileDAO = new BehaviorProfileDAO(pool);
        this.deviceDAO = new TrustedDeviceDAO(pool);
        this.riskFactorDAO = new TransactionRiskFactorDAO(pool);
        this.caseDAO = new InvestigationCaseDAO(pool);
        this.notificationDAO = new SecurityNotificationDAO(pool);
        this.userRiskService = new UserRiskService();
        this.queue = TransactionQueue.getInstance();
    }

    public TransactionService(TransactionDAO transactionDAO, FraudAlertDAO alertDAO,
                              TransactionQueue queue, DBConnectionPool pool) {
        this.transactionDAO = transactionDAO;
        this.alertDAO = alertDAO;
        this.profileDAO = new BehaviorProfileDAO(pool);
        this.deviceDAO = new TrustedDeviceDAO(pool);
        this.riskFactorDAO = new TransactionRiskFactorDAO(pool);
        this.caseDAO = new InvestigationCaseDAO(pool);
        this.notificationDAO = new SecurityNotificationDAO(pool);
        this.userRiskService = new UserRiskService();
        this.queue = queue;
        this.pool = pool;
    }

    /**
     * Builds unified behavioral, geo-travel, device-trust, and multi-window velocity context.
     */
    public Map<String, Object> buildEvaluationContext(Transaction tx) throws DatabaseException {
        AppConfig config = AppConfig.getInstance();
        Map<String, Object> context = new HashMap<>();

        int velocityWindow = config.getVelocityTimeWindowMinutes();
        long now = System.currentTimeMillis();

        int memCount = queue.getRecentTransactionCountForUser(tx.getUserId(), velocityWindow);
        int dbCount = transactionDAO.countTransactionsByUserIdSince(tx.getUserId(),
                new Timestamp(now - (velocityWindow * 60L * 1000L)));
        int vel1m = transactionDAO.countTransactionsByUserIdSince(tx.getUserId(),
                new Timestamp(now - 60_000L));
        int vel5m = transactionDAO.countTransactionsByUserIdSince(tx.getUserId(),
                new Timestamp(now - 300_000L));
        int vel1h = transactionDAO.countTransactionsByUserIdSince(tx.getUserId(),
                new Timestamp(now - 3_600_000L));
        int recentFailed = transactionDAO.countSuspiciousOrBlockedSince(tx.getUserId(),
                new Timestamp(now - 3_600_000L));
        double recentAvgAmount = transactionDAO.getRecentAverageAmount(tx.getUserId(), 5);

        context.put("recentTransactionCount", Math.max(memCount, dbCount));
        context.put("velocityWindowMinutes", velocityWindow);
        context.put("velocity1mCount", vel1m);
        context.put("velocity5mCount", vel5m);
        context.put("velocity1hCount", vel1h);
        context.put("recentFailedCount", recentFailed);
        context.put("recentAvgAmount", recentAvgAmount);

        Optional<UserBehaviorProfile> profOpt = profileDAO.findById(tx.getUserId());
        UserBehaviorProfile profile = profOpt.orElseGet(() -> new UserBehaviorProfile(tx.getUserId()));
        context.put("behaviorProfile", profile);
        if (profile.getCommonLocations() != null) {
            context.put("knownLocations", profile.getCommonLocations());
        }

        // Device trust verification
        boolean deviceTrusted = true;
        boolean newUnseenDevice = false;
        String fp = tx.getDeviceFingerprint();
        if (fp != null && !fp.isBlank()) {
            Optional<TrustedDevice> knownDev = deviceDAO.findByUserAndFingerprint(tx.getUserId(), fp);
            if (knownDev.isPresent()) {
                deviceTrusted = knownDev.get().isTrusted();
            } else {
                int existingTrusted = deviceDAO.countTrustedByUserId(tx.getUserId());
                if (existingTrusted > 0 || fp.startsWith("dev-fp-unknown") || fp.contains("bot") || fp.contains("proxy")) {
                    deviceTrusted = false;
                    newUnseenDevice = true;
                }
            }
        }
        context.put("deviceTrusted", deviceTrusted);
        context.put("newUnseenDevice", newUnseenDevice);

        return context;
    }

    /**
     * Submits a transaction synchronously: evaluates immediately with active engine,
     * persists transaction, risk factors, behavioral profile, devices, alerts, cases,
     * and user notifications within a single manual JDBC transaction boundary.
     */
    public Transaction processTransactionSync(Transaction tx) throws FraudDetectionException, DatabaseException {
        validateTransaction(tx);

        if (tx.getTransactionId() == null || tx.getTransactionId().isBlank()) {
            tx.setTransactionId(generateTransactionId(tx.getTransactionType()));
        }

        long startTime = System.currentTimeMillis();
        queue.incrementInFlight();
        try {
            FraudDetectionEngine engine = EngineFactory.getDefaultEngine();
            Map<String, Object> context = buildEvaluationContext(tx);

            FraudDetectionEngine.FraudEvaluationResult result = engine.evaluate(tx, context);
            tx.setRiskScore(result.getRiskScore());
            tx.setStatus(result.getStatus());
            tx.setEvaluationNotes(result.getExplanation());
            tx.setDecisionEngine(engine.getEngineName());
            tx.setRiskFactors(result.getRiskFactors());

            persistEvaluationAtomically(tx, result, context, startTime);
            return tx;
        } finally {
            queue.decrementInFlight();
        }
    }

    /**
     * Shared atomic JDBC persistence used by both synchronous API/UI processing and async workers.
     */
    public void persistEvaluationAtomically(Transaction tx,
                                            FraudDetectionEngine.FraudEvaluationResult result,
                                            Map<String, Object> context,
                                            long startTimeMs) throws DatabaseException {
        Connection conn = null;
        FraudAlert alert = null;

        try {
            conn = pool.getConnection();
            conn.setAutoCommit(false); // Manual transaction boundary

            transactionDAO.saveWithConnection(conn, tx);
            riskFactorDAO.saveBatchWithConnection(conn, tx.getTransactionId(), result.getRiskFactors());

            // Update Behavioral Profile cleanly
            UserBehaviorProfile profile = (context != null && context.get("behaviorProfile") instanceof UserBehaviorProfile p)
                    ? p
                    : profileDAO.findById(tx.getUserId()).orElseGet(() -> new UserBehaviorProfile(tx.getUserId()));
            BehavioralProfiler.updateProfile(profile, tx);
            profileDAO.saveWithConnection(conn, profile);

            // Track device usage & trust
            if (tx.getDeviceFingerprint() != null && !tx.getDeviceFingerprint().isBlank()) {
                boolean shouldTrust = tx.getStatus() == Transaction.Status.APPROVED
                        && !tx.getDeviceFingerprint().startsWith("dev-fp-unknown");
                Optional<TrustedDevice> existingDev = deviceDAO.findByUserAndFingerprint(tx.getUserId(), tx.getDeviceFingerprint());
                if (existingDev.isEmpty() || existingDev.get().isTrusted()) {
                    TrustedDevice dev = new TrustedDevice(tx.getUserId(), tx.getDeviceFingerprint(),
                            tx.getBrowserInfo(), tx.getIpAddress(),
                            existingDev.map(TrustedDevice::isTrusted).orElse(shouldTrust));
                    deviceDAO.saveOrTouchWithConnection(conn, dev);
                }
            }

            // Escalate alerts, investigation cases & notifications
            if (result.getStatus() == Transaction.Status.BLOCKED || result.getStatus() == Transaction.Status.REVIEW) {
                FraudAlert.Severity severity = (result.getStatus() == Transaction.Status.BLOCKED)
                        ? FraudAlert.Severity.CRITICAL
                        : (result.getRiskScore() >= 0.80 ? FraudAlert.Severity.HIGH : FraudAlert.Severity.MEDIUM);

                alert = new FraudAlert(null, tx.getTransactionId(), tx.getUserId(),
                        result.getExplanation(), severity, false);
                alertDAO.saveWithConnection(conn, alert);

                InvestigationCase invCase = new InvestigationCase(
                        tx.getTransactionId(),
                        tx.getUserId(),
                        "admin",
                        InvestigationCase.CaseStatus.OPEN,
                        severity == FraudAlert.Severity.CRITICAL ? "CRITICAL" : "HIGH",
                        result.getExplanation()
                );
                caseDAO.saveOrUpdateWithConnection(conn, invCase);

                String notifTitle = (result.getStatus() == Transaction.Status.BLOCKED)
                        ? "Transaction Blocked for Your Protection"
                        : "Transaction Flagged Under Review";
                String notifType = (result.getStatus() == Transaction.Status.BLOCKED) ? "TX_BLOCKED" : "TX_REVIEW";
                String notifSev = (result.getStatus() == Transaction.Status.BLOCKED) ? "CRITICAL" : "HIGH";
                notificationDAO.saveWithConnection(conn, new SecurityNotification(
                        tx.getUserId(), tx.getTransactionId(), notifType, notifTitle,
                        String.format("$%,.2f %s at %s was marked %s.",
                                tx.getAmount(), tx.getCurrency(), tx.getLocation(), result.getStatus()),
                        notifSev
                ));
            } else if (context != null && Boolean.TRUE.equals(context.get("newUnseenDevice"))) {
                notificationDAO.saveWithConnection(conn, new SecurityNotification(
                        tx.getUserId(), tx.getTransactionId(), "NEW_DEVICE",
                        "New Device Detected",
                        "A payment was initiated from a previously unseen device (" + tx.getDeviceFingerprint() + ").",
                        "MEDIUM"
                ));
            }

            conn.commit();

            long latency = Math.max(1L, System.currentTimeMillis() - startTimeMs);
            queue.recordEvaluationResult(result.getStatus(), result.getRiskScore(), tx.getAmount(), latency, tx);
            if (alert != null) {
                queue.pushAlert(alert);
            }
            userRiskService.refreshUserRiskClassification(tx.getUserId());

        } catch (SQLException e) {
            pool.recordFailedOperation();
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ignored) {}
            }
            throw new DatabaseException("Failed committing transaction lifecycle for TX: " + tx.getTransactionId(), e);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException ignored) {}
                pool.releaseConnection(conn);
            }
        }
    }

    /**
     * Submits a transaction asynchronously into the producer-consumer pipeline.
     */
    public boolean submitTransactionAsync(Transaction tx) throws FraudDetectionException {
        validateTransaction(tx);
        if (tx.getTransactionId() == null || tx.getTransactionId().isBlank()) {
            tx.setTransactionId(generateTransactionId(tx.getTransactionType()));
        }
        return queue.enqueue(tx);
    }

    public List<Transaction> getUserTransactions(Long userId) throws DatabaseException {
        List<Transaction> list = transactionDAO.findByUserId(userId);
        for (Transaction tx : list) {
            tx.setRiskFactors(riskFactorDAO.findByTransactionId(tx.getTransactionId()));
        }
        return list;
    }

    public List<Transaction> searchTransactions(Long userIdScope, String txQuery, String status, String type,
                                                BigDecimal minAmt, BigDecimal maxAmt,
                                                Timestamp startTs, Timestamp endTs) throws DatabaseException {
        List<Transaction> list = transactionDAO.findByFilters(
                userIdScope, txQuery, status, type, minAmt, maxAmt, startTs, endTs, 250);
        for (Transaction tx : list) {
            tx.setRiskFactors(riskFactorDAO.findByTransactionId(tx.getTransactionId()));
        }
        return list;
    }

    public Optional<Transaction> getTransactionById(String transactionId) throws DatabaseException {
        Optional<Transaction> opt = transactionDAO.findById(transactionId);
        if (opt.isPresent()) {
            opt.get().setRiskFactors(riskFactorDAO.findByTransactionId(transactionId));
        }
        return opt;
    }

    public List<Transaction> getRecentTransactions(int limit) throws DatabaseException {
        return transactionDAO.findRecentTransactions(limit);
    }

    public List<FraudAlert> getUserAlerts(Long userId) throws DatabaseException {
        return alertDAO.findByUserId(userId);
    }

    private void validateTransaction(Transaction tx) throws FraudDetectionException {
        if (tx == null) {
            throw new FraudDetectionException("INVALID_INPUT", "Transaction cannot be null");
        }
        if (tx.getUserId() == null || tx.getUserId() <= 0) {
            throw new FraudDetectionException("INVALID_USER", "Valid User ID is required");
        }
        if (tx.getAmount() == null || tx.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new FraudDetectionException("INVALID_AMOUNT", "Transaction amount must be strictly positive");
        }
        if (tx.getLocation() == null || tx.getLocation().isBlank()) {
            throw new FraudDetectionException("INVALID_LOCATION", "Transaction location is required");
        }

        if (tx instanceof CreditCardTransaction cc) {
            if (cc.getCardNumberLast4() == null || cc.getCardNumberLast4().length() != 4) {
                throw new FraudDetectionException("INVALID_CARD", "Credit card last 4 digits required");
            }
        } else if (tx instanceof WireTransaction wt) {
            if (wt.getRecipientAccount() == null || wt.getRecipientAccount().isBlank()) {
                throw new FraudDetectionException("INVALID_ACCOUNT", "Recipient account is required for wire transfers");
            }
        }
    }

    private String generateTransactionId(Transaction.TransactionType type) {
        String prefix = (type == Transaction.TransactionType.CREDIT_CARD) ? "TX-CC-" : "TX-WT-";
        String uuidPart = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return prefix + uuidPart;
    }
}
