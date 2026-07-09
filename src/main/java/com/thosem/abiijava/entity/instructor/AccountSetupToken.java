package com.thosem.abiijava.entity.instructor;

import com.thosem.abiijava.entity.auth.User;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "account_setup_tokens", indexes =
        @Index(name = "idx_account_setup_user", columnList = "user_id"))
public class AccountSetupToken {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;
    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;
    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;
    @Column(name = "used_at")
    private LocalDateTime usedAt;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected AccountSetupToken() {}
    public AccountSetupToken(User user, String tokenHash, LocalDateTime expiresAt) {
        this.user = user; this.tokenHash = tokenHash; this.expiresAt = expiresAt;
    }
    @PrePersist void onCreate() { publicId = UUID.randomUUID(); createdAt = LocalDateTime.now(); }
    public boolean isUsable(LocalDateTime now) { return usedAt == null && expiresAt.isAfter(now); }
    public void markUsed(LocalDateTime now) { usedAt = now; }
    public User getUser() { return user; }
}
