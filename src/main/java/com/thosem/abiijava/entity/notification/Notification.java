package com.thosem.abiijava.entity.notification;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.enums.NotificationChannel;
import com.thosem.abiijava.enums.NotificationDeliveryMode;
import com.thosem.abiijava.enums.NotificationPriority;
import com.thosem.abiijava.enums.NotificationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "notifications", indexes = {
        @jakarta.persistence.Index(name = "idx_notifications_recipient_created", columnList = "recipient_id, created_at"),
        @jakarta.persistence.Index(name = "idx_notifications_delivery", columnList = "status, delivery_mode, scheduled_at"),
        @jakarta.persistence.Index(name = "idx_notifications_recipient_read", columnList = "recipient_id, read_at")
})
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", nullable = false)
    private User recipient;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationChannel channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_mode", nullable = false, length = 30)
    private NotificationDeliveryMode deliveryMode;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Column(name = "target_address", length = 255)
    private String targetAddress;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationPriority priority = NotificationPriority.NORMAL;

    @Column(name = "scheduled_at")
    private LocalDateTime scheduledAt;

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    @Column(name = "failed_at")
    private LocalDateTime failedAt;

    @Column(name = "failure_reason", columnDefinition = "TEXT")
    private String failureReason;

    @Column(name = "retry_count", nullable = false)
    private int retryCount = 0;

    @Column(name = "max_retries", nullable = false)
    private int maxRetries = 3;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Transient
    private String deliveryMessage;

    protected Notification() {
    }

    public Notification(
            User recipient,
            NotificationChannel channel,
            NotificationDeliveryMode deliveryMode,
            String title,
            String message,
            String targetAddress,
            NotificationStatus status,
            NotificationPriority priority,
            LocalDateTime scheduledAt
    ) {
        this.recipient = recipient;
        this.channel = channel;
        this.deliveryMode = deliveryMode;
        this.title = title;
        this.message = message;
        this.targetAddress = targetAddress;
        this.status = status;
        this.priority = priority;
        this.scheduledAt = scheduledAt;
    }

    @PrePersist
    protected void onCreate() {
        this.publicId = UUID.randomUUID();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public User getRecipient() {
        return recipient;
    }

    public NotificationChannel getChannel() {
        return channel;
    }

    public NotificationDeliveryMode getDeliveryMode() {
        return deliveryMode;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public String getDeliveryMessage() {
        return deliveryMessage != null ? deliveryMessage : message;
    }

    public void setDeliveryMessage(String deliveryMessage) {
        this.deliveryMessage = deliveryMessage;
    }

    public String getTargetAddress() {
        return targetAddress;
    }

    public NotificationStatus getStatus() {
        return status;
    }

    public NotificationPriority getPriority() {
        return priority;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public LocalDateTime getSentAt() {
        return sentAt;
    }

    public LocalDateTime getReadAt() {
        return readAt;
    }

    public LocalDateTime getFailedAt() {
        return failedAt;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public int getMaxRetries() {
        return maxRetries;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void markProcessing() {
        this.status = NotificationStatus.PROCESSING;
    }

    public void markSent(LocalDateTime sentAt) {
        this.status = NotificationStatus.SENT;
        this.sentAt = sentAt;
        this.failureReason = null;
    }

    public void markPendingAfterFailure(String reason) {
        this.retryCount++;
        this.failureReason = reason;
        this.status = NotificationStatus.PENDING;
    }

    public void markFailed(String reason, LocalDateTime failedAt) {
        this.retryCount++;
        this.failureReason = reason;
        this.failedAt = failedAt;
        this.status = NotificationStatus.FAILED;
    }

    public void markRead(LocalDateTime readAt) {
        if (this.readAt == null) {
            this.readAt = readAt;
        }
    }
}
