package model;

import java.io.Serializable;
import java.sql.Timestamp;
import java.time.Instant;

/**
 * Domain model representing a formal fraud investigation workflow case.
 */
public class InvestigationCase implements Serializable {

    private static final long serialVersionUID = 1L;

    public enum CaseStatus {
        OPEN,
        IN_PROGRESS,
        ESCALATED,
        RESOLVED_APPROVED,
        RESOLVED_BLOCKED,
        FALSE_POSITIVE
    }

    private Long caseId;
    private String transactionId;
    private Long userId;
    private String assignedAdmin;
    private CaseStatus caseStatus = CaseStatus.OPEN;
    private String priority = "HIGH";
    private String resolutionSummary;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public InvestigationCase() {
        Timestamp now = Timestamp.from(Instant.now());
        this.createdAt = now;
        this.updatedAt = now;
    }

    public InvestigationCase(String transactionId, Long userId, String assignedAdmin,
                             CaseStatus caseStatus, String priority, String resolutionSummary) {
        this();
        this.transactionId = transactionId;
        this.userId = userId;
        this.assignedAdmin = assignedAdmin;
        this.caseStatus = caseStatus != null ? caseStatus : CaseStatus.OPEN;
        this.priority = priority != null ? priority : "HIGH";
        this.resolutionSummary = resolutionSummary;
    }

    public Long getCaseId() { return caseId; }
    public void setCaseId(Long caseId) { this.caseId = caseId; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getAssignedAdmin() { return assignedAdmin; }
    public void setAssignedAdmin(String assignedAdmin) { this.assignedAdmin = assignedAdmin; }

    public CaseStatus getCaseStatus() { return caseStatus; }
    public void setCaseStatus(CaseStatus caseStatus) { this.caseStatus = caseStatus; }

    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }

    public String getResolutionSummary() { return resolutionSummary; }
    public void setResolutionSummary(String resolutionSummary) { this.resolutionSummary = resolutionSummary; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}
