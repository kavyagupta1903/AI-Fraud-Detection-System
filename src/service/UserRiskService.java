package service;

import config.DBConnectionPool;
import dao.AuditLogDAO;
import dao.SecurityNotificationDAO;
import dao.TransactionDAO;
import dao.TrustedDeviceDAO;
import dao.UserDAO;
import exception.DatabaseException;
import model.AuditLog;
import model.SecurityNotification;
import model.User;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Phase 3 User Risk Profile & Account Security Governance Service.
 */
public class UserRiskService {

    private final UserDAO userDAO;
    private final TransactionDAO transactionDAO;
    private final TrustedDeviceDAO deviceDAO;
    private final AuditLogDAO auditLogDAO;
    private final SecurityNotificationDAO notificationDAO;

    public UserRiskService() {
        DBConnectionPool pool = DBConnectionPool.getInstance();
        this.userDAO = new UserDAO(pool);
        this.transactionDAO = new TransactionDAO(pool);
        this.deviceDAO = new TrustedDeviceDAO(pool);
        this.auditLogDAO = new AuditLogDAO(pool);
        this.notificationDAO = new SecurityNotificationDAO(pool);
    }

    /**
     * Recomputes a user's risk classification from persisted transactions without altering admin-set status.
     */
    public String refreshUserRiskClassification(Long userId) {
        if (userId == null) return "LOW";
        try {
            Optional<User> opt = userDAO.findById(userId);
            if (opt.isEmpty()) return "LOW";
            User user = opt.get();

            Map<String, Object> stats = transactionDAO.aggregateUserStats(userId);
            double avgRisk = ((Number) stats.getOrDefault("avgRisk", 0.0)).doubleValue();
            int blockedCount = ((Number) stats.getOrDefault("blockedCount", 0)).intValue();
            int suspiciousCount = ((Number) stats.getOrDefault("suspiciousCount", 0)).intValue();

            String classification;
            if (blockedCount >= 3 || avgRisk >= 0.75) {
                classification = "CRITICAL";
            } else if (blockedCount >= 1 || suspiciousCount >= 3 || avgRisk >= 0.50) {
                classification = "HIGH";
            } else if (suspiciousCount >= 1 || avgRisk >= 0.30) {
                classification = "MEDIUM";
            } else {
                classification = "LOW";
            }

            if (!classification.equals(user.getRiskClassification())) {
                userDAO.updateAccountRiskAndStatus(userId, user.getAccountStatus(), classification);
            }
            return classification;
        } catch (Exception ignored) {
            return "LOW";
        }
    }

    /**
     * Returns enriched risk profile summaries for all users in the system.
     */
    public List<Map<String, Object>> getAllUserRiskProfiles() throws DatabaseException {
        List<User> users = userDAO.findAll();
        List<Map<String, Object>> profiles = new ArrayList<>();
        for (User u : users) {
            Map<String, Object> stats = transactionDAO.aggregateUserStats(u.getUserId());
            int trustedDevices = deviceDAO.countTrustedByUserId(u.getUserId());

            Map<String, Object> row = new HashMap<>();
            row.put("user", u);
            row.put("totalTx", stats.getOrDefault("totalTx", 0));
            row.put("avgRisk", String.format("%.2f", ((Number) stats.getOrDefault("avgRisk", 0.0)).doubleValue()));
            row.put("suspiciousCount", stats.getOrDefault("suspiciousCount", 0));
            row.put("blockedCount", stats.getOrDefault("blockedCount", 0));
            row.put("trustedDeviceCount", trustedDevices);
            profiles.add(row);
        }
        return profiles;
    }

    /**
     * Explicit admin action to flag, restore, or lock a user account with immutable audit logging.
     */
    public boolean updateUserAccountSecurity(Long userId, String newStatus, String newClassification,
                                             String adminUsername, String reason) throws DatabaseException {
        Optional<User> opt = userDAO.findById(userId);
        if (opt.isEmpty()) return false;
        User target = opt.get();

        String status = (newStatus != null && !newStatus.isBlank()) ? newStatus.toUpperCase() : target.getAccountStatus();
        String riskClass = (newClassification != null && !newClassification.isBlank())
                ? newClassification.toUpperCase() : target.getRiskClassification();

        boolean updated = userDAO.updateAccountRiskAndStatus(userId, status, riskClass);
        if (updated) {
            try {
                auditLogDAO.save(new AuditLog(null, "USER_RISK_UPDATE", adminUsername,
                        "USER-" + userId + " (" + target.getUsername() + ")",
                        String.format("Status: %s -> %s, Risk: %s -> %s. Reason: %s",
                                target.getAccountStatus(), status, target.getRiskClassification(), riskClass,
                                reason != null ? reason : "Admin review")));
                notificationDAO.save(new SecurityNotification(userId, null, "ACCOUNT_SECURITY",
                        "Account Security Status Updated",
                        "Your account security status is now " + status + ". Contact compliance if you need assistance.",
                        "FLAGGED".equals(status) || "LOCKED".equals(status) ? "HIGH" : "INFO"));
            } catch (Exception ignored) {}
        }
        return updated;
    }
}
