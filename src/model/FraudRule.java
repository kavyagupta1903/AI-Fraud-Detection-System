package model;

import java.io.Serializable;
import java.sql.Timestamp;
import java.time.Instant;

/**
 * Dynamic fraud detection rule managed by administrators in real time.
 */
public class FraudRule implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum RuleType {
        AMOUNT,
        LOCATION,
        VELOCITY,
        DEVICE,
        PATTERN
    }

    private Long ruleId;
    private String ruleCode;
    private String ruleName;
    private String description;
    private RuleType ruleType;
    private double thresholdValue;
    private double riskWeight;
    private int priority = 10;
    private boolean enabled = true;
    private int triggerCount;
    private String updatedBy;
    private Timestamp updatedAt;

    public FraudRule() {
        this.updatedAt = Timestamp.from(Instant.now());
    }

    public FraudRule(Long ruleId, String ruleCode, String ruleName, String description,
                     RuleType ruleType, double thresholdValue, double riskWeight,
                     int priority, boolean enabled, String updatedBy) {
        this.ruleId = ruleId;
        this.ruleCode = ruleCode;
        this.ruleName = ruleName;
        this.description = description;
        this.ruleType = ruleType;
        this.thresholdValue = thresholdValue;
        this.riskWeight = riskWeight;
        this.priority = priority;
        this.enabled = enabled;
        this.updatedBy = updatedBy;
        this.updatedAt = Timestamp.from(Instant.now());
    }

    public Long getRuleId() { return ruleId; }
    public void setRuleId(Long ruleId) { this.ruleId = ruleId; }

    public String getRuleCode() { return ruleCode; }
    public void setRuleCode(String ruleCode) { this.ruleCode = ruleCode; }

    public String getRuleName() { return ruleName; }
    public void setRuleName(String ruleName) { this.ruleName = ruleName; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public RuleType getRuleType() { return ruleType; }
    public void setRuleType(RuleType ruleType) { this.ruleType = ruleType; }

    public double getThresholdValue() { return thresholdValue; }
    public void setThresholdValue(double thresholdValue) { this.thresholdValue = thresholdValue; }

    public double getRiskWeight() { return riskWeight; }
    public void setRiskWeight(double riskWeight) { this.riskWeight = riskWeight; }

    public int getPriority() { return priority; }
    public void setPriority(int priority) { this.priority = priority; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public int getTriggerCount() { return triggerCount; }
    public void setTriggerCount(int triggerCount) { this.triggerCount = triggerCount; }

    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}
