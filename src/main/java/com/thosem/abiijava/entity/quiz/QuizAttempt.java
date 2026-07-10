package com.thosem.abiijava.entity.quiz;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.enums.quiz.QuizAttemptStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "quiz_attempts")
public class QuizAttempt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "public_id", nullable = false, unique = true, updatable = false) private UUID publicId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "quiz_id", nullable = false) private Quiz quiz;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "student_id", nullable = false) private User student;
    @Column(name = "score_percentage", precision = 5, scale = 2) private BigDecimal scorePercentage;
    @Column(nullable = false) private boolean passed;
    @Column(name = "attempt_number", nullable = false) private int attemptNumber;
    @Column(name = "is_latest_attempt", nullable = false) private boolean latestAttempt = true;
    @Column(name = "started_at", nullable = false) private LocalDateTime startedAt;
    @Column(name = "submitted_at") private LocalDateTime submittedAt;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private QuizAttemptStatus status = QuizAttemptStatus.IN_PROGRESS;
    protected QuizAttempt() {}
    @PrePersist void onCreate() { publicId = UUID.randomUUID(); startedAt = LocalDateTime.now(); }
}
