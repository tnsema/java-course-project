package com.thosem.abiijava.entity.course;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "course_modules", indexes = @Index(name = "idx_modules_course_sort", columnList = "course_id, sort_order"))
public class CourseModule {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "course_id", nullable = false)
    private Course course;
    @Column(nullable = false, length = 180)
    private String title;
    @Column(length = 1500)
    private String description;
    @Column(name = "final_overview", length = 2000)
    private String finalOverview;
    @Column(name = "is_free_preview", nullable = false)
    private boolean freePreview;
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
    protected CourseModule() {}
    public CourseModule(Course course, String title, String description, String finalOverview, boolean freePreview, int sortOrder) {
        this.course = course; this.title = title; this.description = description; this.finalOverview = finalOverview; this.freePreview = freePreview; this.sortOrder = sortOrder;
    }
    @PrePersist void onCreate() { publicId = UUID.randomUUID(); createdAt = LocalDateTime.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }
    public void update(String title, String description, String finalOverview, boolean freePreview, int sortOrder) {
        this.title = title;
        this.description = description;
        this.finalOverview = finalOverview;
        this.freePreview = freePreview;
        this.sortOrder = sortOrder;
    }
    public UUID getPublicId() { return publicId; }
    public Course getCourse() { return course; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getFinalOverview() { return finalOverview; }
    public boolean isFreePreview() { return freePreview; }
    public int getSortOrder() { return sortOrder; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
