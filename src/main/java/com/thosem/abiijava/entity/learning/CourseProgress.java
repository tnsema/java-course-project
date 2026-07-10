package com.thosem.abiijava.entity.learning;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.Lesson;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "course_progress", uniqueConstraints = @UniqueConstraint(name = "uk_course_progress_student_course", columnNames = {"student_id", "course_id"}))
public class CourseProgress {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "student_id", nullable = false) private User student;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "course_id", nullable = false) private Course course;
    @Column(name = "completed_lessons", nullable = false) private int completedLessons;
    @Column(name = "total_lessons", nullable = false) private int totalLessons;
    @Column(name = "progress_percentage", nullable = false) private int progressPercentage;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "last_accessed_lesson_id") private Lesson lastAccessedLesson;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;
    protected CourseProgress() {}
    public CourseProgress(User student, Course course) { this.student = student; this.course = course; }
    @PrePersist @PreUpdate void touch() { updatedAt = LocalDateTime.now(); }
    public void recalculate(int completedLessons, int totalLessons, Lesson lastAccessedLesson) {
        this.completedLessons = completedLessons; this.totalLessons = totalLessons; this.lastAccessedLesson = lastAccessedLesson;
        this.progressPercentage = totalLessons == 0 ? 0 : (int) Math.round(completedLessons * 100.0 / totalLessons);
    }
    public int getProgressPercentage() { return progressPercentage; }
}
