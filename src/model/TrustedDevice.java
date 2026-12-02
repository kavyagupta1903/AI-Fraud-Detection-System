package model;

import java.io.Serializable;
import java.sql.Timestamp;
import java.time.Instant;

/**
 * Represents a known or revoked client device associated with a user account.
 */
public class TrustedDevice implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long deviceId;
    private Long userId;
    private String deviceFingerprint;
    private String browserInfo;
    private String ipAddress;
    private boolean trusted = true;
    private Timestamp firstSeen;
    private Timestamp lastSeen;
    private Timestamp revokedAt;

    public TrustedDevice() {
        Timestamp now = Timestamp.from(Instant.now());
        this.firstSeen = now;
        this.lastSeen = now;
    }

    public TrustedDevice(Long userId, String deviceFingerprint, String browserInfo, String ipAddress, boolean trusted) {
        this();
        this.userId = userId;
        this.deviceFingerprint = deviceFingerprint;
        this.browserInfo = browserInfo;
        this.ipAddress = ipAddress;
        this.trusted = trusted;
    }

    public Long getDeviceId() { return deviceId; }
    public void setDeviceId(Long deviceId) { this.deviceId = deviceId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getDeviceFingerprint() { return deviceFingerprint; }
    public void setDeviceFingerprint(String deviceFingerprint) { this.deviceFingerprint = deviceFingerprint; }

    public String getBrowserInfo() { return browserInfo; }
    public void setBrowserInfo(String browserInfo) { this.browserInfo = browserInfo; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public boolean isTrusted() { return trusted; }
    public void setTrusted(boolean trusted) { this.trusted = trusted; }

    public Timestamp getFirstSeen() { return firstSeen; }
    public void setFirstSeen(Timestamp firstSeen) { this.firstSeen = firstSeen; }

    public Timestamp getLastSeen() { return lastSeen; }
    public void setLastSeen(Timestamp lastSeen) { this.lastSeen = lastSeen; }

    public Timestamp getRevokedAt() { return revokedAt; }
    public void setRevokedAt(Timestamp revokedAt) { this.revokedAt = revokedAt; }
}
