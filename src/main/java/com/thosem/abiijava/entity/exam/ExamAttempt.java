package com.thosem.abiijava.entity.exam;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.enums.exam.ExamAttemptStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "exam_attempts")
public class ExamAttempt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "public_id", nullable = false, unique = true, updatable = false) private UUID publicId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "exam_id", nullable = false) private Exam exam;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "student_id", nullable = false) private User student;
    @Column(name = "score_percentage", precision = 5, scale = 2) private BigDecimal scorePercentage;
    @Column(nullable = false) private boolean passed;
    @Column(name = "attempt_number", nullable = false) private int attemptNumber;
    @Column(name = "started_at", nullable = false) private LocalDateTime startedAt;
    @Column(name = "expires_at") private LocalDateTime expiresAt;
    @Column(name = "submitted_at") private LocalDateTime submittedAt;
    @Column(name = "violation_count", nullable = false) private int violationCount;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private ExamAttemptStatus status = ExamAttemptStatus.IN_PROGRESS;
    protected ExamAttempt() {}
    @PrePersist void onCreate() { publicId = UUID.randomUUID(); startedAt = LocalDateTime.now(); }
}
