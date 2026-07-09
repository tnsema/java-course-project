package com.thosem.abiijava.entity.security;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "mfa_recovery_codes")
public class MfaRecoveryCode {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "credential_id", nullable = false)
    private MfaCredential credential;

    @Column(name = "code_hash", nullable = false, unique = true, length = 64)
    private String codeHash;

    @Column(name = "used_at")
    private LocalDateTime usedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected MfaRecoveryCode() {}

    public MfaRecoveryCode(MfaCredential credential, String codeHash) {
        this.credential = credential;
        this.codeHash = codeHash;
    }

    @PrePersist
    void create() { createdAt = LocalDateTime.now(); }

    public String getCodeHash() { return codeHash; }
    public boolean isUnused() { return usedAt == null; }
    public void consume(LocalDateTime now) { usedAt = now; }
}
