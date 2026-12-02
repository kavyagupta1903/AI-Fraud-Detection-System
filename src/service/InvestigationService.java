package service;

import config.DBConnectionPool;
import dao.AuditLogDAO;
import dao.BehaviorProfileDAO;
import dao.FraudAlertDAO;
import dao.InvestigationCaseDAO;
import dao.SecurityNotificationDAO;
import dao.TransactionDAO;
import dao.TransactionRiskFactorDAO;
import dao.TrustedDeviceDAO;
import dao.UserDAO;
import exception.DatabaseException;
import model.AuditLog;
import model.FraudAlert;
import model.InvestigationCase;
import model.InvestigationNote;
import model.SecurityNotification;
import model.Transaction;
import model.TransactionRiskFactor;
import model.TrustedDevice;
import model.User;
import model.UserBehaviorProfile;
import thread.TransactionQueue;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Phase 3 Fraud Investigation Workspace Service orchestrating case dossiers,
 * analyst triage actions, investigation notes, alert resolution, and immutable audit trails.
 */
public class InvestigationService {

    private final TransactionDAO transactionDAO;
    private final UserDAO userDAO;
    private final BehaviorProfileDAO profileDAO;
    private final TrustedDeviceDAO deviceDAO;
    private final TransactionRiskFactorDAO riskFactorDAO;
    private final FraudAlertDAO alertDAO;
    private final InvestigationCaseDAO caseDAO;
    private final SecurityNotificationDAO notificationDAO;
    private final AuditLogDAO auditLogDAO;
    private final UserRiskService userRiskService;
    private final TransactionQueue queue;

    public InvestigationService() {
        DBConnectionPool pool = DBConnectionPool.getInstance();
        this.transactionDAO = new TransactionDAO(pool);
        this.userDAO = new UserDAO(pool);
        this.profileDAO = new BehaviorProfileDAO(pool);
        this.deviceDAO = new TrustedDeviceDAO(pool);
        this.riskFactorDAO = new TransactionRiskFactorDAO(pool);
        this.alertDAO = new FraudAlertDAO(pool);
        this.caseDAO = new InvestigationCaseDAO(pool);
        this.notificationDAO = new SecurityNotificationDAO(pool);
        this.auditLogDAO = new AuditLogDAO(pool);
        this.userRiskService = new UserRiskService();
        this.queue = TransactionQueue.getInstance();
    }

    public List<InvestigationCase> getAllCases() throws DatabaseException {
        return caseDAO.findAll();
    }

    /**
     * Assembles the complete forensic dossier for a transaction or investigation case.
     */
    public Map<String, Object> loadInvestigationDossier(String transactionId) throws DatabaseException {
        Map<String, Object> dossier = new HashMap<>();
        Optional<Transaction> txOpt = transactionDAO.findById(transactionId);
        if (txOpt.isEmpty()) {
            return dossier;
        }
        Transaction tx = txOpt.get();
        dossier.put("transaction", tx);

        Optional<User> userOpt = userDAO.findById(tx.getUserId());
        userOpt.ifPresent(u -> dossier.put("subjectUser", u));

        Optional<UserBehaviorProfile> profOpt = profileDAO.findById(tx.getUserId());
        profOpt.ifPresent(p -> dossier.put("behaviorProfile", p));

        List<Transaction> userHistory = transactionDAO.findByUserId(tx.getUserId());
        dossier.put("userTransactions", userHistory);

        List<TrustedDevice> devices = deviceDAO.findByUserId(tx.getUserId());
        dossier.put("userDevices", devices);

        List<Map<String, Object>> locationHistory = transactionDAO.findLocationHistoryByUserId(tx.getUserId());
        dossier.put("locationHistory", locationHistory);

        List<TransactionRiskFactor> riskFactors = riskFactorDAO.findByTransactionId(transactionId);
        dossier.put("riskFactors", riskFactors);

        List<FraudAlert> allAlerts = alertDAO.findByUserId(tx.getUserId()).stream()
                .filter(a -> transactionId.equals(a.getTransactionId()))
                .toList();
        dossier.put("relatedAlerts", allAlerts);

        // Ensure an investigation case record exists for this transaction when inspected
        Optional<InvestigationCase> caseOpt = caseDAO.findByTransactionId(transactionId);
        InvestigationCase invCase;
        if (caseOpt.isPresent()) {
            invCase = caseOpt.get();
        } else {
            String priority = tx.getStatus() == Transaction.Status.BLOCKED ? "CRITICAL"
                    : (tx.getStatus() == Transaction.Status.REVIEW ? "HIGH" : "MEDIUM");
            invCase = caseDAO.save(new InvestigationCase(transactionId, tx.getUserId(), "admin",
                    InvestigationCase.CaseStatus.OPEN, priority, tx.getEvaluationNotes()));
        }
        dossier.put("investigationCase", invCase);
        dossier.put("caseNotes", invCase.getCaseId() != null
                ? caseDAO.findNotesByCaseId(invCase.getCaseId()) : Collections.emptyList());

        return dossier;
    }

    public boolean performCaseAction(String transactionId, String actionType, String noteText, String adminUsername)
            throws DatabaseException {
        Optional<Transaction> txOpt = transactionDAO.findById(transactionId);
        if (txOpt.isEmpty()) return false;
        Transaction tx = txOpt.get();

        InvestigationCase invCase = caseDAO.findByTransactionId(transactionId).orElseGet(() ->
                new InvestigationCase(transactionId, tx.getUserId(), adminUsername,
                        InvestigationCase.CaseStatus.OPEN, "HIGH", tx.getEvaluationNotes()));
        invCase.setAssignedAdmin(adminUsername);

        switch (actionType) {
            case "approve" -> {
                transactionDAO.updateStatusAndRisk(transactionId, tx.getRiskScore(),
                        Transaction.Status.APPROVED, "Investigation Resolved: APPROVED by " + adminUsername, tx.getDecisionEngine());
                invCase.setCaseStatus(InvestigationCase.CaseStatus.RESOLVED_APPROVED);
                invCase.setResolutionSummary("Approved by " + adminUsername);
                caseDAO.save(invCase);
                recordAudit("CASE_APPROVE", adminUsername, transactionId, "Approved transaction via Investigation Workspace");
                notifyUser(tx.getUserId(), transactionId, "INVESTIGATION_RESOLVED",
                        "Transaction Approved After Review",
                        "Payment " + transactionId + " has been verified and cleared by our security team.", "INFO");
            }
            case "false_positive" -> {
                if (tx.getStatus() != Transaction.Status.APPROVED) {
                    queue.incrementFalsePositive();
                }
                transactionDAO.updateStatusAndRisk(transactionId, tx.getRiskScore(),
                        Transaction.Status.APPROVED, "Marked FALSE POSITIVE and cleared by " + adminUsername, tx.getDecisionEngine());
                invCase.setCaseStatus(InvestigationCase.CaseStatus.FALSE_POSITIVE);
                invCase.setResolutionSummary("Marked as False Positive by " + adminUsername);
                caseDAO.save(invCase);
                recordAudit("CASE_FALSE_POSITIVE", adminUsername, transactionId, "Marked flagged transaction as False Positive");
                notifyUser(tx.getUserId(), transactionId, "INVESTIGATION_RESOLVED",
                        "Security Hold Cleared",
                        "Payment " + transactionId + " was reviewed as a false alarm and approved.", "INFO");
            }
            case "block" -> {
                transactionDAO.updateStatusAndRisk(transactionId, 1.0,
                        Transaction.Status.BLOCKED, "Investigation Confirmed FRAUD & BLOCKED by " + adminUsername, tx.getDecisionEngine());
                invCase.setCaseStatus(InvestigationCase.CaseStatus.RESOLVED_BLOCKED);
                invCase.setPriority("CRITICAL");
                invCase.setResolutionSummary("Confirmed fraud & blocked by " + adminUsername);
                caseDAO.save(invCase);
                recordAudit("CASE_BLOCK", adminUsername, transactionId, "Confirmed fraud and permanently blocked via Investigation Workspace");
                notifyUser(tx.getUserId(), transactionId, "TX_BLOCKED",
                        "Security Block Confirmed",
                        "Payment " + transactionId + " remains blocked following analyst investigation.", "CRITICAL");
            }
            case "escalate" -> {
                transactionDAO.updateStatusAndRisk(transactionId, Math.max(tx.getRiskScore(), 0.80),
                        Transaction.Status.REVIEW, "Investigation ESCALATED by " + adminUsername, tx.getDecisionEngine());
                invCase.setCaseStatus(InvestigationCase.CaseStatus.ESCALATED);
                invCase.setPriority("CRITICAL");
                invCase.setResolutionSummary("Escalated to senior compliance by " + adminUsername);
                caseDAO.save(invCase);
                recordAudit("CASE_ESCALATE", adminUsername, transactionId, "Escalated investigation to senior compliance");
            }
            case "resolve_alerts" -> {
                List<FraudAlert> alerts = alertDAO.findByUserId(tx.getUserId());
                for (FraudAlert al : alerts) {
                    if (transactionId.equals(al.getTransactionId()) && !al.isRead()) {
                        alertDAO.markAsRead(al.getAlertId());
                    }
                }
                recordAudit("ALERT_RESOLVED", adminUsername, transactionId, "Marked associated fraud alerts as resolved/read");
            }
            default -> { /* add_note only */ }
        }

        if (noteText != null && !noteText.isBlank()) {
            InvestigationCase persisted = caseDAO.findByTransactionId(transactionId).orElse(null);
            if (persisted == null || persisted.getCaseId() == null) {
                persisted = caseDAO.save(invCase);
            }
            if (persisted != null && persisted.getCaseId() != null) {
                caseDAO.addNote(new InvestigationNote(persisted.getCaseId(), adminUsername, noteText.trim()));
                recordAudit("CASE_NOTE_ADDED", adminUsername, transactionId, "Added investigation note: " + noteText.trim());
            }
        }

        userRiskService.refreshUserRiskClassification(tx.getUserId());
        return true;
    }

    private void recordAudit(String action, String actor, String targetId, String details) {
        try {
            auditLogDAO.save(new AuditLog(null, action, actor, targetId, details));
        } catch (Exception ignored) {}
    }

    private void notifyUser(Long userId, String txId, String type, String title, String message, String severity) {
        try {
            notificationDAO.save(new SecurityNotification(userId, txId, type, title, message, severity));
        } catch (Exception ignored) {}
    }
}
