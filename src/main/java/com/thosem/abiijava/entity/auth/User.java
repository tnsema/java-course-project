package com.thosem.abiijava.entity.auth;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;
import com.thosem.abiijava.enums.AccountStatus;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users", indexes = {
        @Index(name = "idx_users_account_status", columnList = "account_status"),
        @Index(name = "idx_users_locked_until", columnList = "locked_until")
})
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(nullable = true, unique = true, length = 20)
    private String phone;

    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_status", nullable = false)
    private AccountStatus accountStatus = AccountStatus.PENDING_VERIFICATION;

    @Column(name = "email_verified_at")
    private LocalDateTime emailVerifiedAt;

    @Column(name = "phone_verified_at")
    private LocalDateTime phoneVerifiedAt;

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    @Column(name = "failed_login_attempts", nullable = false)
    private Integer failedLoginAttempts = 0;

    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;

    @Column(name = "password_change_required", nullable = false)
    private boolean passwordChangeRequired = false;

    @Column(name = "temporary_password_expires_at")
    private LocalDateTime temporaryPasswordExpiresAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id"),
            uniqueConstraints = @UniqueConstraint(
                    name = "uk_user_roles_user_role",
                    columnNames = {"user_id", "role_id"}
            ),
            indexes = {
                    @Index(name = "idx_user_roles_user", columnList = "user_id"),
                    @Index(name = "idx_user_roles_role", columnList = "role_id")
            }
    )
    private Set<Role> roles = new HashSet<>();

    protected User() {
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

    public User(String email, String phone, String passwordHash) {
        this.email = email;
        this.phone = phone;
        this.passwordHash = passwordHash;
    }

    public Long getId() {
        return id;
    }

    public UUID getPublicId() {
        return publicId;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public static User pendingAccountSetup(String email, String phone) {
        return new User(email, phone, null);
    }

    public AccountStatus getAccountStatus() {
        return accountStatus;
    }

    public LocalDateTime getEmailVerifiedAt() {
        return emailVerifiedAt;
    }

    public LocalDateTime getPhoneVerifiedAt() {
        return phoneVerifiedAt;
    }

    public void markEmailVerified(LocalDateTime verifiedAt) {
        this.emailVerifiedAt = verifiedAt;
        if (this.accountStatus == AccountStatus.PENDING_VERIFICATION) {
            this.accountStatus = AccountStatus.ACTIVE;
        }
    }

    public void markPhoneVerified(LocalDateTime verifiedAt) {
        this.phoneVerifiedAt = verifiedAt;
    }

    public void updatePasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public void completeAccountSetup(String passwordHash, LocalDateTime completedAt) {
        this.passwordHash = passwordHash;
        this.emailVerifiedAt = completedAt;
        this.accountStatus = AccountStatus.ACTIVE;
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
    }

    public void provisionAdminAccount(LocalDateTime provisionedAt, LocalDateTime passwordExpiresAt) {
        this.emailVerifiedAt = provisionedAt;
        this.accountStatus = AccountStatus.ACTIVE;
        this.passwordChangeRequired = true;
        this.temporaryPasswordExpiresAt = passwordExpiresAt;
    }

    public boolean isPasswordChangeRequired() {
        return passwordChangeRequired;
    }

    public boolean isTemporaryPasswordExpired(LocalDateTime now) {
        return passwordChangeRequired
                && temporaryPasswordExpiresAt != null
                && !temporaryPasswordExpiresAt.isAfter(now);
    }

    public void completeRequiredPasswordChange(String passwordHash) {
        this.passwordHash = passwordHash;
        this.passwordChangeRequired = false;
        this.temporaryPasswordExpiresAt = null;
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
    }

    public Integer getFailedLoginAttempts() {
        return failedLoginAttempts;
    }

    public LocalDateTime getLockedUntil() {
        return lockedUntil;
    }

    public void recordFailedLogin(int maximumAttempts, LocalDateTime lockUntil) {
        if (this.accountStatus == AccountStatus.LOCKED
                && this.lockedUntil != null
                && this.lockedUntil.isAfter(LocalDateTime.now())) {
            return;
        }
        this.failedLoginAttempts++;
        if (this.failedLoginAttempts >= maximumAttempts) {
            this.accountStatus = AccountStatus.LOCKED;
            this.lockedUntil = lockUntil;
        }
    }

    public void recordSuccessfulLogin(LocalDateTime loginAt) {
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
        this.lastLoginAt = loginAt;
        if (this.accountStatus == AccountStatus.LOCKED) {
            this.accountStatus = this.emailVerifiedAt == null
                    ? AccountStatus.PENDING_VERIFICATION
                    : AccountStatus.ACTIVE;
        }
    }

    public void unlockIfExpired(LocalDateTime now) {
        if (this.accountStatus == AccountStatus.LOCKED
                && this.lockedUntil != null
                && !this.lockedUntil.isAfter(now)) {
            this.failedLoginAttempts = 0;
            this.lockedUntil = null;
            this.accountStatus = this.emailVerifiedAt == null
                    ? AccountStatus.PENDING_VERIFICATION
                    : AccountStatus.ACTIVE;
        }
    }

    public Set<Role> getRoles() {
        return roles;
    }

    public void addRole(Role role) {
        this.roles.add(role);
        role.getUsers().add(this);
    }
}
