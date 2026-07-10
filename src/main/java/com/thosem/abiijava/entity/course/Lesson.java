package com.thosem.abiijava.entity.course;

import com.thosem.abiijava.enums.course.LessonStatus;
import com.thosem.abiijava.enums.course.LessonType;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "lessons", indexes = {
        @Index(name = "idx_lessons_module_sort", columnList = "module_id, sort_order"),
        @Index(name = "idx_lessons_status", columnList = "status")
})
public class Lesson {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "module_id", nullable = false)
    private CourseModule module;
    @Column(nullable = false, length = 180)
    private String title;
    @Column(length = 1500)
    private String description;
    @Enumerated(EnumType.STRING) @Column(name = "lesson_type", nullable = false, length = 30)
    private LessonType lessonType;
    @Column(name = "estimated_duration_minutes")
    private Integer estimatedDurationMinutes;
    @Column(name = "content_text", columnDefinition = "TEXT")
    private String contentText;
    @Column(name = "media_path", length = 500)
    private String mediaPath;
    @Column(name = "external_url", length = 1000)
    private String externalUrl;
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30)
    private LessonStatus status = LessonStatus.DRAFT;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
    protected Lesson() {}
    public Lesson(CourseModule module, String title, String description, LessonType lessonType, Integer estimatedDurationMinutes,
                  String contentText, String mediaPath, String externalUrl, int sortOrder) {
        this.module = module; this.title = title; this.description = description; this.lessonType = lessonType;
        this.estimatedDurationMinutes = estimatedDurationMinutes; this.contentText = contentText; this.mediaPath = mediaPath;
        this.externalUrl = externalUrl; this.sortOrder = sortOrder;
    }
    @PrePersist void onCreate() { publicId = UUID.randomUUID(); createdAt = LocalDateTime.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }
    public void update(String title, String description, LessonType lessonType, Integer estimatedDurationMinutes,
                       String contentText, String mediaPath, String externalUrl, int sortOrder) {
        this.title = title;
        this.description = description;
        this.lessonType = lessonType;
        this.estimatedDurationMinutes = estimatedDurationMinutes;
        this.contentText = contentText;
        if (mediaPath != null) this.mediaPath = mediaPath;
        this.externalUrl = externalUrl;
        this.sortOrder = sortOrder;
    }
    public void publish() { status = LessonStatus.PUBLISHED; }
    public UUID getPublicId() { return publicId; }
    public CourseModule getModule() { return module; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public LessonType getLessonType() { return lessonType; }
    public Integer getEstimatedDurationMinutes() { return estimatedDurationMinutes; }
    public String getContentText() { return contentText; }
    public String getMediaPath() { return mediaPath; }
    public String getExternalUrl() { return externalUrl; }
    public int getSortOrder() { return sortOrder; }
    public LessonStatus getStatus() { return status; }
}
