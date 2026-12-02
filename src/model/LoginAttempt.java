package model;

import java.io.Serializable;
import java.sql.Timestamp;
import java.time.Instant;

/**
 * Audit record of authentication attempts for lockout enforcement and security visibility.
 */
public class LoginAttempt implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long attemptId;
    private String username;
    private String ipAddress;
    private String userAgent;
    private boolean success;
    private String failureReason;
    private Timestamp attemptedAt;

    public LoginAttempt() {
        this.attemptedAt = Timestamp.from(Instant.now());
    }

    public LoginAttempt(String username, String ipAddress, String userAgent, boolean success, String failureReason) {
        this();
        this.username = username;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.success = success;
        this.failureReason = failureReason;
    }

    public Long getAttemptId() { return attemptId; }
    public void setAttemptId(Long attemptId) { this.attemptId = attemptId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }

    public Timestamp getAttemptedAt() { return attemptedAt; }
    public void setAttemptedAt(Timestamp attemptedAt) { this.attemptedAt = attemptedAt; }
}
