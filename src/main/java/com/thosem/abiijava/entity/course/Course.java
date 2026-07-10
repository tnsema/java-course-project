package com.thosem.abiijava.entity.course;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.enums.course.CourseLevel;
import com.thosem.abiijava.enums.course.CourseStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "courses", indexes = {
        @Index(name = "idx_courses_slug", columnList = "slug"),
        @Index(name = "idx_courses_status", columnList = "status"),
        @Index(name = "idx_courses_owner", columnList = "owner_id")
})
public class Course {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;
    @Column(nullable = false, length = 180)
    private String title;
    @Column(nullable = false, unique = true, length = 220)
    private String slug;
    @Column(name = "short_description", nullable = false, length = 400)
    private String shortDescription;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Column(name = "course_image_path", length = 500)
    private String courseImagePath;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price = BigDecimal.ZERO;
    @Column(name = "currency_code", nullable = false, length = 3)
    private String currencyCode = "ZAR";
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CourseLevel level = CourseLevel.BEGINNER;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CourseStatus status = CourseStatus.DRAFT;
    @Column(name = "review_notes", length = 4000)
    private String reviewNotes;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by")
    private User reviewedBy;
    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;
    @Column(name = "published_at")
    private LocalDateTime publishedAt;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder asc")
    private List<CourseModule> modules = new ArrayList<>();

    protected Course() {}

    public Course(User owner, String title, String slug, String shortDescription, String description,
                  BigDecimal price, String currencyCode, CourseLevel level, String courseImagePath) {
        this.owner = owner;
        this.title = title;
        this.slug = slug;
        this.shortDescription = shortDescription;
        this.description = description;
        this.price = price == null ? BigDecimal.ZERO : price;
        this.currencyCode = currencyCode == null || currencyCode.isBlank() ? "ZAR" : currencyCode;
        this.level = level == null ? CourseLevel.BEGINNER : level;
        this.courseImagePath = courseImagePath;
    }

    @PrePersist void onCreate() { publicId = UUID.randomUUID(); createdAt = LocalDateTime.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }

    public void update(String title, String slug, String shortDescription, String description,
                       BigDecimal price, String currencyCode, CourseLevel level, String courseImagePath) {
        this.title = title;
        this.slug = slug;
        this.shortDescription = shortDescription;
        this.description = description;
        this.price = price == null ? BigDecimal.ZERO : price;
        this.currencyCode = currencyCode == null || currencyCode.isBlank() ? "ZAR" : currencyCode;
        this.level = level == null ? CourseLevel.BEGINNER : level;
        if (courseImagePath != null) this.courseImagePath = courseImagePath;
    }

    public void submitForReview() { status = CourseStatus.PENDING_REVIEW; reviewNotes = null; reviewedBy = null; reviewedAt = null; }
    public void approve(User reviewer) { status = CourseStatus.PUBLISHED; reviewedBy = reviewer; reviewedAt = LocalDateTime.now(); publishedAt = reviewedAt; reviewNotes = null; }
    public void reject(User reviewer, String notes) { status = CourseStatus.REJECTED; reviewedBy = reviewer; reviewedAt = LocalDateTime.now(); reviewNotes = notes; }
    public void requestChanges(User reviewer, String notes) { status = CourseStatus.CHANGES_REQUESTED; reviewedBy = reviewer; reviewedAt = LocalDateTime.now(); reviewNotes = notes; }

    public Long getId() { return id; }
    public UUID getPublicId() { return publicId; }
    public User getOwner() { return owner; }
    public String getTitle() { return title; }
    public String getSlug() { return slug; }
    public String getShortDescription() { return shortDescription; }
    public String getDescription() { return description; }
    public String getCourseImagePath() { return courseImagePath; }
    public BigDecimal getPrice() { return price; }
    public String getCurrencyCode() { return currencyCode; }
    public CourseLevel getLevel() { return level; }
    public CourseStatus getStatus() { return status; }
    public String getReviewNotes() { return reviewNotes; }
    public User getReviewedBy() { return reviewedBy; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<CourseModule> getModules() { return modules; }
}
