package com.thosem.abiijava.entity.payment;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.enums.payment.InvoiceStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "invoices", indexes = @Index(name = "idx_invoices_student", columnList = "student_id"))
public class Invoice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "public_id", nullable = false, unique = true, updatable = false) private UUID publicId;
    @Column(name = "invoice_number", nullable = false, unique = true, length = 60) private String invoiceNumber;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "student_id", nullable = false) private User student;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "course_id", nullable = false) private Course course;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal amount;
    @Column(name = "currency_code", nullable = false, length = 3) private String currencyCode = "ZAR";
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private InvoiceStatus status = InvoiceStatus.PENDING;
    @Column(name = "due_at") private LocalDateTime dueAt;
    @Column(name = "paid_at") private LocalDateTime paidAt;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;
    protected Invoice() {}
    @PrePersist void onCreate() { publicId = UUID.randomUUID(); createdAt = LocalDateTime.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }
}
