package com.thosem.abiijava.entity.learning;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Lesson;
import com.thosem.abiijava.enums.learning.LessonProgressStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "lesson_progress", uniqueConstraints = @UniqueConstraint(name = "uk_lesson_progress_student_lesson", columnNames = {"student_id", "lesson_id"}))
public class LessonProgress {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "student_id", nullable = false) private User student;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "lesson_id", nullable = false) private Lesson lesson;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private LessonProgressStatus status = LessonProgressStatus.NOT_STARTED;
    @Column(name = "completed_at") private LocalDateTime completedAt;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;
    protected LessonProgress() {}
    public LessonProgress(User student, Lesson lesson) { this.student = student; this.lesson = lesson; }
    @PrePersist void onCreate() { createdAt = LocalDateTime.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }
    public void complete() { status = LessonProgressStatus.COMPLETED; completedAt = LocalDateTime.now(); }
    public LessonProgressStatus getStatus() { return status; }
}
