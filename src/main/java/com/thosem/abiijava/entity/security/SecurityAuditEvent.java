package com.thosem.abiijava.entity.security;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "security_audit_events", indexes = {
        @Index(name = "idx_security_audit_created", columnList = "created_at"),
        @Index(name = "idx_security_audit_actor", columnList = "actor_public_id"),
        @Index(name = "idx_security_audit_target", columnList = "target_public_id")
})
public class SecurityAuditEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;
    @Column(name = "event_type", nullable = false, length = 80, updatable = false)
    private String eventType;
    @Column(nullable = false, length = 20, updatable = false)
    private String outcome;
    @Column(name = "actor_public_id", updatable = false)
    private UUID actorPublicId;
    @Column(name = "target_public_id", updatable = false)
    private UUID targetPublicId;
    @Column(length = 500, updatable = false)
    private String detail;
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected SecurityAuditEvent() {}

    public SecurityAuditEvent(String eventType, String outcome, UUID actorPublicId,
                              UUID targetPublicId, String detail) {
        this.eventType = eventType;
        this.outcome = outcome;
        this.actorPublicId = actorPublicId;
        this.targetPublicId = targetPublicId;
        this.detail = detail;
    }

    @PrePersist
    void onCreate() {
        publicId = UUID.randomUUID();
        createdAt = LocalDateTime.now();
    }
}
