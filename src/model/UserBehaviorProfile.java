package model;

import java.io.Serializable;
import java.sql.Timestamp;
import java.time.Instant;

/**
 * Persistent behavioral spending & context baseline per user account.
 */
public class UserBehaviorProfile implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long userId;
    private int txCount;
    private double avgAmount;
    private double m2Amount; // Running sum of squares for Welford's online std dev
    private double stdDevAmount;
    private double maxAmount;
    private String commonLocations; // Pipe-delimited known locations
    private String commonDevices;   // Pipe-delimited known fingerprints
    private String preferredTxType = "CREDIT_CARD";
    private String commonHours;     // Pipe/comma-delimited active UTC hours
    private String lastLocation;
    private Timestamp lastTxTimestamp;
    private Timestamp updatedAt;

    public UserBehaviorProfile() {
        this.updatedAt = Timestamp.from(Instant.now());
    }

    public UserBehaviorProfile(Long userId) {
        this.userId = userId;
        this.updatedAt = Timestamp.from(Instant.now());
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public int getTxCount() { return txCount; }
    public void setTxCount(int txCount) { this.txCount = txCount; }

    public double getAvgAmount() { return avgAmount; }
    public void setAvgAmount(double avgAmount) { this.avgAmount = avgAmount; }

    public double getM2Amount() { return m2Amount; }
    public void setM2Amount(double m2Amount) { this.m2Amount = m2Amount; }

    public double getStdDevAmount() { return stdDevAmount; }
    public void setStdDevAmount(double stdDevAmount) { this.stdDevAmount = stdDevAmount; }

    public double getMaxAmount() { return maxAmount; }
    public void setMaxAmount(double maxAmount) { this.maxAmount = maxAmount; }

    public String getCommonLocations() { return commonLocations; }
    public void setCommonLocations(String commonLocations) { this.commonLocations = commonLocations; }

    public String getCommonDevices() { return commonDevices; }
    public void setCommonDevices(String commonDevices) { this.commonDevices = commonDevices; }

    public String getPreferredTxType() { return preferredTxType; }
    public void setPreferredTxType(String preferredTxType) { this.preferredTxType = preferredTxType; }

    public String getCommonHours() { return commonHours; }
    public void setCommonHours(String commonHours) { this.commonHours = commonHours; }

    public String getLastLocation() { return lastLocation; }
    public void setLastLocation(String lastLocation) { this.lastLocation = lastLocation; }

    public Timestamp getLastTxTimestamp() { return lastTxTimestamp; }
    public void setLastTxTimestamp(Timestamp lastTxTimestamp) { this.lastTxTimestamp = lastTxTimestamp; }

    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp updatedAt) { this.updatedAt = updatedAt; }
}
