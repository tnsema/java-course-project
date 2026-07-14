package com.thosem.abiijava.entity.learning;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.enums.learning.EnrollmentStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "enrollments", uniqueConstraints = @UniqueConstraint(name = "uk_enrollment_student_course", columnNames = {"student_id", "course_id"}))
public class Enrollment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "public_id", nullable = false, unique = true, updatable = false) private UUID publicId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "student_id", nullable = false) private User student;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "course_id", nullable = false) private Course course;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private EnrollmentStatus status = EnrollmentStatus.PENDING_PAYMENT;
    @Column(name = "enrolled_at", nullable = false) private LocalDateTime enrolledAt;
    @Column(name = "activated_at") private LocalDateTime activatedAt;
    @Column(name = "completed_at") private LocalDateTime completedAt;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;
    protected Enrollment() {}
    public Enrollment(User student, Course course, EnrollmentStatus status) { this.student = student; this.course = course; this.status = status; this.enrolledAt = LocalDateTime.now(); if (status == EnrollmentStatus.ACTIVE) this.activatedAt = enrolledAt; }
    @PrePersist void onCreate() { publicId = UUID.randomUUID(); createdAt = LocalDateTime.now(); updatedAt = createdAt; if (enrolledAt == null) enrolledAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }
    public void activate() { status = EnrollmentStatus.ACTIVE; activatedAt = LocalDateTime.now(); }
    public UUID getPublicId() { return publicId; }
    public User getStudent() { return student; }
    public Course getCourse() { return course; }
    public EnrollmentStatus getStatus() { return status; }
    public LocalDateTime getEnrolledAt() { return enrolledAt; }
    public LocalDateTime getActivatedAt() { return activatedAt; }
}
