package model;

import java.io.Serializable;
import java.sql.Timestamp;
import java.time.Instant;

/**
 * User-facing security notification for blocked/flagged transactions, new devices, and case resolutions.
 */
public class SecurityNotification implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long notificationId;
    private Long userId;
    private String transactionId;
    private String notificationType;
    private String title;
    private String message;
    private String severity = "INFO";
    private boolean read;
    private Timestamp createdAt;

    public SecurityNotification() {
        this.createdAt = Timestamp.from(Instant.now());
    }

    public SecurityNotification(Long userId, String transactionId, String notificationType,
                                String title, String message, String severity) {
        this();
        this.userId = userId;
        this.transactionId = transactionId;
        this.notificationType = notificationType;
        this.title = title;
        this.message = message;
        this.severity = severity != null ? severity : "INFO";
    }

    public Long getNotificationId() { return notificationId; }
    public void setNotificationId(Long notificationId) { this.notificationId = notificationId; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public String getNotificationType() { return notificationType; }
    public void setNotificationType(String notificationType) { this.notificationType = notificationType; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
