package com.thosem.abiijava.entity.exam;

import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.enums.exam.ExamStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "exams")
public class Exam {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "public_id", nullable = false, unique = true, updatable = false) private UUID publicId;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "course_id", nullable = false, unique = true) private Course course;
    @Column(nullable = false, length = 180) private String title;
    @Column(length = 1500) private String description;
    @Column(name = "pass_percentage", nullable = false) private int passPercentage = 70;
    @Column(name = "duration_minutes", nullable = false) private int durationMinutes = 60;
    @Column(name = "question_count_per_attempt", nullable = false) private int questionCountPerAttempt = 20;
    @Column(name = "attempt_limit", nullable = false) private int attemptLimit = 3;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private ExamStatus status = ExamStatus.DRAFT;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;
    protected Exam() {}
    @PrePersist void onCreate() { publicId = UUID.randomUUID(); createdAt = LocalDateTime.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }
}
