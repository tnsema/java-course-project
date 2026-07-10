package com.thosem.abiijava.entity.course;

import com.thosem.abiijava.enums.course.AttachmentType;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "lesson_attachments")
public class LessonAttachment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "lesson_id", nullable = false)
    private Lesson lesson;
    @Column(nullable = false, length = 180)
    private String title;
    @Enumerated(EnumType.STRING) @Column(name = "attachment_type", nullable = false, length = 20)
    private AttachmentType attachmentType;
    @Column(name = "file_name", length = 255)
    private String fileName;
    @Column(name = "file_path", length = 500)
    private String filePath;
    @Column(name = "file_type", length = 100)
    private String fileType;
    @Column(name = "file_size")
    private Long fileSize;
    @Column(name = "external_url", length = 1000)
    private String externalUrl;
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;
    protected LessonAttachment() {}
    @PrePersist void onCreate() { publicId = UUID.randomUUID(); createdAt = LocalDateTime.now(); }
}
