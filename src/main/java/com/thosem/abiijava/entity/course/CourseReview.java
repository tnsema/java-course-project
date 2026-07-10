package com.thosem.abiijava.entity.course;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.enums.course.CourseReviewDecision;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "course_reviews", indexes = @Index(name = "idx_course_reviews_course", columnList = "course_id, created_at"))
public class CourseReview {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "course_id", nullable = false)
    private Course course;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "reviewer_id", nullable = false)
    private User reviewer;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40)
    private CourseReviewDecision decision;
    @Column(nullable = false, length = 4000)
    private String comments;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected CourseReview() {}

    public CourseReview(Course course, User reviewer, CourseReviewDecision decision, String comments) {
        this.course = course;
        this.reviewer = reviewer;
        this.decision = decision;
        this.comments = comments;
    }

    @PrePersist void onCreate() { publicId = UUID.randomUUID(); createdAt = LocalDateTime.now(); }
    public User getReviewer() { return reviewer; }
    public CourseReviewDecision getDecision() { return decision; }
    public String getComments() { return comments; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
