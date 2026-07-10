package com.thosem.abiijava.entity.quiz;

import com.thosem.abiijava.entity.course.CourseModule;
import com.thosem.abiijava.enums.quiz.QuizStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "quizzes")
public class Quiz {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "public_id", nullable = false, unique = true, updatable = false) private UUID publicId;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "module_id", nullable = false, unique = true) private CourseModule module;
    @Column(nullable = false, length = 180) private String title;
    @Column(length = 1500) private String description;
    @Column(name = "pass_percentage") private Integer passPercentage;
    @Column(name = "duration_minutes") private Integer durationMinutes;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private QuizStatus status = QuizStatus.DRAFT;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;
    protected Quiz() {}
    @PrePersist void onCreate() { publicId = UUID.randomUUID(); createdAt = LocalDateTime.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }
}
