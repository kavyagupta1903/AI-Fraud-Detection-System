package model;

import java.io.Serializable;
import java.sql.Timestamp;
import java.time.Instant;

/**
 * Individual risk factor explaining why a transaction received its risk score.
 * Provides plain-language explanations suitable for member and analyst visibility.
 */
public class TransactionRiskFactor implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long factorId;
    private String transactionId;
    private String factorCode;
    private String factorCategory;
    private double scoreContribution;
    private String userExplanation;
    private Timestamp createdAt;

    public TransactionRiskFactor() {
        this.createdAt = Timestamp.from(Instant.now());
    }

    public TransactionRiskFactor(String transactionId, String factorCode, String factorCategory,
                                 double scoreContribution, String userExplanation) {
        this();
        this.transactionId = transactionId;
        this.factorCode = factorCode;
        this.factorCategory = factorCategory;
        this.scoreContribution = scoreContribution;
        this.userExplanation = userExplanation;
    }

    public Long getFactorId() { return factorId; }
    public void setFactorId(Long factorId) { this.factorId = factorId; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getFactorCode() { return factorCode; }
    public void setFactorCode(String factorCode) { this.factorCode = factorCode; }

    public String getFactorCategory() { return factorCategory; }
    public void setFactorCategory(String factorCategory) { this.factorCategory = factorCategory; }

    public double getScoreContribution() { return scoreContribution; }
    public void setScoreContribution(double scoreContribution) { this.scoreContribution = scoreContribution; }

    public String getUserExplanation() { return userExplanation; }
    public void setUserExplanation(String userExplanation) { this.userExplanation = userExplanation; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
