package com.thosem.abiijava.entity.security;

import com.thosem.abiijava.entity.auth.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "mfa_credentials")
public class MfaCredential {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "encrypted_secret", nullable = false, length = 512)
    private String encryptedSecret;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "enabled_at")
    private LocalDateTime enabledAt;

    @Column(name = "last_used_time_step")
    private Long lastUsedTimeStep;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected MfaCredential() {}

    public MfaCredential(User user, String encryptedSecret) {
        this.user = user;
        this.encryptedSecret = encryptedSecret;
    }

    @PrePersist
    void create() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void update() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getEncryptedSecret() { return encryptedSecret; }
    public boolean isEnabled() { return enabled; }
    public LocalDateTime getEnabledAt() { return enabledAt; }
    public Long getLastUsedTimeStep() { return lastUsedTimeStep; }

    public void enable(LocalDateTime now) {
        enabled = true;
        enabledAt = now;
        lastUsedTimeStep = null;
    }

    public void rotateSecret(String encryptedSecret) {
        this.encryptedSecret = encryptedSecret;
    }

    public void disable() {
        enabled = false;
        enabledAt = null;
        lastUsedTimeStep = null;
    }

    public void recordTimeStep(long timeStep) {
        lastUsedTimeStep = timeStep;
    }
}
