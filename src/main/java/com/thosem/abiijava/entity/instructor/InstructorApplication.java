package com.thosem.abiijava.entity.instructor;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.enums.instructor.InstructorApplicationStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.security.MessageDigest;
import java.util.UUID;

@Entity
@Table(name = "instructor_applications", indexes = {
        @Index(name = "idx_instructor_app_status_created", columnList = "status, created_at"),
        @Index(name = "idx_instructor_app_email", columnList = "email")
})
public class InstructorApplication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;
    @Column(name = "middle_name", length = 100)
    private String middleName;
    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;
    @Column(nullable = false, length = 254)
    private String email;
    @Column(length = 20)
    private String phone;
    @Column(nullable = false, length = 4000)
    private String bio;
    @Column(nullable = false, length = 1000)
    private String expertise;
    @Column(nullable = false, length = 4000)
    private String motivation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private InstructorApplicationStatus status = InstructorApplicationStatus.PENDING;

    @Column(name = "review_notes", length = 4000)
    private String reviewNotes;
    @Column(name = "applicant_token_hash", length = 64)
    private String applicantTokenHash;
    @Column(name = "applicant_token_expires_at")
    private LocalDateTime applicantTokenExpiresAt;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;
    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected InstructorApplication() {}

    public InstructorApplication(String firstName, String middleName, String lastName, String email,
                                 String phone, String bio, String expertise, String motivation,
                                 String applicantTokenHash, LocalDateTime applicantTokenExpiresAt) {
        this.firstName = firstName;
        this.middleName = middleName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
        this.bio = bio;
        this.expertise = expertise;
        this.motivation = motivation;
        this.applicantTokenHash = applicantTokenHash;
        this.applicantTokenExpiresAt = applicantTokenExpiresAt;
    }

    @PrePersist
    void onCreate() {
        publicId = UUID.randomUUID();
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() { updatedAt = LocalDateTime.now(); }

    public void startReview(User reviewer) {
        requireStatus(InstructorApplicationStatus.PENDING, InstructorApplicationStatus.MORE_INFORMATION_REQUIRED);
        status = InstructorApplicationStatus.UNDER_REVIEW;
        reviewedBy = reviewer;
        reviewedAt = LocalDateTime.now();
    }

    public void approve(User reviewer, String notes) {
        requireStatus(InstructorApplicationStatus.PENDING, InstructorApplicationStatus.UNDER_REVIEW);
        status = InstructorApplicationStatus.APPROVED;
        reviewNotes = clean(notes);
        reviewedBy = reviewer;
        reviewedAt = LocalDateTime.now();
    }

    public void reject(User reviewer, String notes) {
        requireStatus(InstructorApplicationStatus.PENDING, InstructorApplicationStatus.UNDER_REVIEW);
        status = InstructorApplicationStatus.REJECTED;
        reviewNotes = requireNotes(notes);
        reviewedBy = reviewer;
        reviewedAt = LocalDateTime.now();
    }

    public void requestMoreInformation(User reviewer, String notes) {
        requireStatus(InstructorApplicationStatus.PENDING, InstructorApplicationStatus.UNDER_REVIEW);
        status = InstructorApplicationStatus.MORE_INFORMATION_REQUIRED;
        reviewNotes = requireNotes(notes);
        reviewedBy = reviewer;
        reviewedAt = LocalDateTime.now();
    }

    public void rotateApplicantToken(String tokenHash, LocalDateTime expiresAt) {
        this.applicantTokenHash = tokenHash;
        this.applicantTokenExpiresAt = expiresAt;
    }

    public boolean applicantTokenMatches(String tokenHash, LocalDateTime now) {
        return applicantTokenHash != null
                && applicantTokenExpiresAt != null
                && applicantTokenExpiresAt.isAfter(now)
                && MessageDigest.isEqual(
                applicantTokenHash.getBytes(java.nio.charset.StandardCharsets.US_ASCII),
                tokenHash.getBytes(java.nio.charset.StandardCharsets.US_ASCII));
    }

    public void consumeApplicantToken() {
        applicantTokenHash = null;
        applicantTokenExpiresAt = null;
    }

    public void resubmit(String firstName, String middleName, String lastName, String phone,
                         String bio, String expertise, String motivation) {
        requireStatus(InstructorApplicationStatus.MORE_INFORMATION_REQUIRED);
        this.firstName = firstName;
        this.middleName = middleName;
        this.lastName = lastName;
        this.phone = phone;
        this.bio = bio;
        this.expertise = expertise;
        this.motivation = motivation;
        this.status = InstructorApplicationStatus.PENDING;
    }

    private void requireStatus(InstructorApplicationStatus... allowed) {
        for (var value : allowed) if (status == value) return;
        throw new IllegalStateException("Application cannot be changed from status " + status + ".");
    }

    private String requireNotes(String notes) {
        String value = clean(notes);
        if (value == null) throw new IllegalArgumentException("Review notes are required.");
        return value;
    }

    private String clean(String value) {
        if (value == null || value.isBlank()) return null;
        String cleaned = value.trim();
        if (cleaned.length() > 4000) throw new IllegalArgumentException("Review notes must not exceed 4000 characters.");
        return cleaned;
    }

    public UUID getPublicId() { return publicId; }
    public String getFirstName() { return firstName; }
    public String getMiddleName() { return middleName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getBio() { return bio; }
    public String getExpertise() { return expertise; }
    public String getMotivation() { return motivation; }
    public InstructorApplicationStatus getStatus() { return status; }
    public String getReviewNotes() { return reviewNotes; }
    public User getReviewedBy() { return reviewedBy; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
