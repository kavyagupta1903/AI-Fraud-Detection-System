package service;

import config.DBConnectionPool;
import dao.AuditLogDAO;
import dao.FraudRuleDAO;
import exception.DatabaseException;
import exception.ThresholdOutOfBoundsException;
import model.AuditLog;
import model.FraudRule;

import java.util.List;
import java.util.Optional;

/**
 * Phase 3 Dynamic Fraud Rule Management Service with boundary validation and audit logging.
 */
public class RuleManagementService {

    private final FraudRuleDAO ruleDAO;
    private final AuditLogDAO auditLogDAO;

    public RuleManagementService() {
        DBConnectionPool pool = DBConnectionPool.getInstance();
        this.ruleDAO = new FraudRuleDAO(pool);
        this.auditLogDAO = new AuditLogDAO(pool);
    }

    public List<FraudRule> getAllRules() throws DatabaseException {
        return ruleDAO.findAll();
    }

    public FraudRule createRule(String code, String name, String description, String ruleTypeStr,
                                double thresholdValue, double riskWeight, int priority, boolean enabled,
                                String adminUsername)
            throws ThresholdOutOfBoundsException, DatabaseException {
        validateRuleParameters(code, name, thresholdValue, riskWeight, priority);

        FraudRule.RuleType ruleType = FraudRule.RuleType.valueOf(ruleTypeStr.trim().toUpperCase());
        FraudRule rule = new FraudRule(null, code.trim().toUpperCase(), name.trim(),
                description != null ? description.trim() : "", ruleType, thresholdValue, riskWeight,
                priority, enabled, adminUsername);

        FraudRule saved = ruleDAO.save(rule);
        try {
            auditLogDAO.save(new AuditLog(null, "RULE_CREATED", adminUsername, saved.getRuleCode(),
                    String.format("Created rule '%s' (%s, threshold=%.2f, weight=%.2f, priority=%d)",
                            saved.getRuleName(), ruleType, thresholdValue, riskWeight, priority)));
        } catch (Exception ignored) {}
        return saved;
    }

    public boolean updateRule(Long ruleId, String name, String description, String ruleTypeStr,
                              double thresholdValue, double riskWeight, int priority, boolean enabled,
                              String adminUsername)
            throws ThresholdOutOfBoundsException, DatabaseException {
        Optional<FraudRule> opt = ruleDAO.findById(ruleId);
        if (opt.isEmpty()) return false;
        FraudRule existing = opt.get();

        validateRuleParameters(existing.getRuleCode(), name, thresholdValue, riskWeight, priority);

        existing.setRuleName(name.trim());
        existing.setDescription(description != null ? description.trim() : existing.getDescription());
        existing.setRuleType(FraudRule.RuleType.valueOf(ruleTypeStr.trim().toUpperCase()));
        existing.setThresholdValue(thresholdValue);
        existing.setRiskWeight(riskWeight);
        existing.setPriority(priority);
        existing.setEnabled(enabled);
        existing.setUpdatedBy(adminUsername);

        boolean updated = ruleDAO.update(existing);
        if (updated) {
            try {
                auditLogDAO.save(new AuditLog(null, "RULE_UPDATED", adminUsername, existing.getRuleCode(),
                        String.format("Updated rule '%s': threshold=%.2f, weight=%.2f, priority=%d, enabled=%s",
                                existing.getRuleName(), thresholdValue, riskWeight, priority, enabled)));
            } catch (Exception ignored) {}
        }
        return updated;
    }

    public boolean toggleRule(Long ruleId, boolean enabled, String adminUsername) throws DatabaseException {
        Optional<FraudRule> opt = ruleDAO.findById(ruleId);
        if (opt.isEmpty()) return false;
        FraudRule rule = opt.get();
        boolean done = ruleDAO.toggleRule(ruleId, enabled, adminUsername);
        if (done) {
            try {
                auditLogDAO.save(new AuditLog(null, "RULE_TOGGLED", adminUsername, rule.getRuleCode(),
                        "Set rule '" + rule.getRuleName() + "' enabled=" + enabled));
            } catch (Exception ignored) {}
        }
        return done;
    }

    private void validateRuleParameters(String code, String name, double thresholdValue,
                                        double riskWeight, int priority) throws ThresholdOutOfBoundsException {
        if (code == null || code.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("Rule code and rule name are required.");
        }
        if (thresholdValue < 0.0) {
            throw new ThresholdOutOfBoundsException("Rule threshold value must be non-negative.", thresholdValue, 0.0, 1000000.0);
        }
        if (riskWeight < 0.0 || riskWeight > 1.0) {
            throw new ThresholdOutOfBoundsException("Rule risk weight must be between 0.0 and 1.0.", riskWeight, 0.0, 1.0);
        }
        if (priority < 1 || priority > 100) {
            throw new ThresholdOutOfBoundsException("Rule priority must be between 1 and 100.", priority, 1.0, 100.0);
        }
    }
}
