package com.thosem.abiijava.entity.verification;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.enums.NotificationChannel;
import com.thosem.abiijava.enums.VerificationPurpose;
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

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "verification_codes", indexes = {
        @jakarta.persistence.Index(
                name = "idx_verification_user_purpose_created",
                columnList = "user_id, purpose, created_at"
        ),
        @jakarta.persistence.Index(name = "idx_verification_expires", columnList = "expires_at")
})
public class VerificationCode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private VerificationPurpose purpose;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private NotificationChannel channel;

    @Column(name = "code_hash", nullable = false, length = 255)
    private String codeHash;

    @Column(name = "target_address", nullable = false, length = 255)
    private String targetAddress;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "used_at")
    private LocalDateTime usedAt;

    @Column(name = "failed_attempts", nullable = false, columnDefinition = "integer default 0")
    private int failedAttempts;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected VerificationCode() {
    }

    public VerificationCode(
            User user,
            VerificationPurpose purpose,
            NotificationChannel channel,
            String codeHash,
            String targetAddress,
            LocalDateTime expiresAt
    ) {
        this.user = user;
        this.purpose = purpose;
        this.channel = channel;
        this.codeHash = codeHash;
        this.targetAddress = targetAddress;
        this.expiresAt = expiresAt;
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

    public User getUser() {
        return user;
    }

    public VerificationPurpose getPurpose() {
        return purpose;
    }

    public NotificationChannel getChannel() {
        return channel;
    }

    public String getCodeHash() {
        return codeHash;
    }

    public String getTargetAddress() {
        return targetAddress;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public LocalDateTime getUsedAt() {
        return usedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public int getFailedAttempts() {
        return failedAttempts;
    }

    public boolean isActive(LocalDateTime now, int maxAttempts) {
        return usedAt == null && expiresAt.isAfter(now) && failedAttempts < maxAttempts;
    }

    public void markUsed(LocalDateTime usedAt) {
        this.usedAt = usedAt;
    }

    public void recordFailedAttempt(LocalDateTime attemptedAt, int maxAttempts) {
        this.failedAttempts++;
        if (this.failedAttempts >= maxAttempts) {
            this.usedAt = attemptedAt;
        }
    }
}
