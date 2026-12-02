package model;

import java.io.Serializable;
import java.sql.Timestamp;
import java.time.Instant;

/**
 * Domain model representing a system user (User or Admin) with security and risk profile attributes.
 */
public class User implements Serializable {

    private static final long serialVersionUID = 2L;

    public enum Role {
        ADMIN,
        USER
    }

    private Long userId;
    private String username;
    private String passwordHash;
    private Role role;
    private String email;
    private String accountStatus = "ACTIVE"; // ACTIVE, FLAGGED, LOCKED
    private String riskClassification = "LOW"; // LOW, MEDIUM, HIGH, CRITICAL
    private int failedLoginAttempts;
    private Timestamp lockedUntil;
    private Timestamp lastLoginAt;
    private String lastLoginIp;
    private Timestamp createdAt;

    public User() {
        this.createdAt = Timestamp.from(Instant.now());
    }

    public User(Long userId, String username, String passwordHash, Role role, String email) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.email = email;
        this.createdAt = Timestamp.from(Instant.now());
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) {
        this.accountStatus = (accountStatus != null && !accountStatus.isBlank()) ? accountStatus : "ACTIVE";
    }

    public String getRiskClassification() { return riskClassification; }
    public void setRiskClassification(String riskClassification) {
        this.riskClassification = (riskClassification != null && !riskClassification.isBlank()) ? riskClassification : "LOW";
    }

    public int getFailedLoginAttempts() { return failedLoginAttempts; }
    public void setFailedLoginAttempts(int failedLoginAttempts) { this.failedLoginAttempts = failedLoginAttempts; }

    public Timestamp getLockedUntil() { return lockedUntil; }
    public void setLockedUntil(Timestamp lockedUntil) { this.lockedUntil = lockedUntil; }

    public Timestamp getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(Timestamp lastLoginAt) { this.lastLoginAt = lastLoginAt; }

    public String getLastLoginIp() { return lastLoginIp; }
    public void setLastLoginIp(String lastLoginIp) { this.lastLoginIp = lastLoginIp; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    public boolean isAdmin() { return this.role == Role.ADMIN; }

    public boolean isCurrentlyLocked() {
        return lockedUntil != null && lockedUntil.getTime() > System.currentTimeMillis();
    }

    @Override
    public String toString() {
        return String.format("User[id=%d, username='%s', role=%s, status=%s, risk=%s]",
                userId, username, role, accountStatus, riskClassification);
    }
}
