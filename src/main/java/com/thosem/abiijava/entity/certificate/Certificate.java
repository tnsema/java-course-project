package com.thosem.abiijava.entity.certificate;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.exam.ExamAttempt;
import com.thosem.abiijava.enums.certificate.CertificateStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "certificates", indexes = @Index(name = "idx_certificates_student_course", columnList = "student_id, course_id"))
public class Certificate {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "public_id", nullable = false, unique = true, updatable = false) private UUID publicId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "student_id", nullable = false) private User student;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "course_id", nullable = false) private Course course;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "exam_attempt_id", nullable = false, unique = true) private ExamAttempt examAttempt;
    @Column(name = "certificate_number", nullable = false, unique = true, length = 80) private String certificateNumber;
    @Column(name = "verification_code", nullable = false, unique = true, length = 80) private String verificationCode;
    @Column(name = "pdf_path", length = 500) private String pdfPath;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private CertificateStatus status = CertificateStatus.ACTIVE;
    @Column(name = "issued_at", nullable = false) private LocalDateTime issuedAt;
    @Column(name = "revoked_at") private LocalDateTime revokedAt;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt;
    protected Certificate() {}
    @PrePersist void onCreate() { publicId = UUID.randomUUID(); issuedAt = LocalDateTime.now(); createdAt = issuedAt; }
}
