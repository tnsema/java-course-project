package com.thosem.abiijava.entity.payment;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.enums.payment.PaymentMethod;
import com.thosem.abiijava.enums.payment.PaymentProvider;
import com.thosem.abiijava.enums.payment.PaymentStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payments")
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "public_id", nullable = false, unique = true, updatable = false) private UUID publicId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "invoice_id", nullable = false) private Invoice invoice;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "student_id", nullable = false) private User student;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "course_id", nullable = false) private Course course;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private PaymentProvider provider;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private PaymentMethod method;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal amount;
    @Column(name = "currency_code", nullable = false, length = 3) private String currencyCode = "ZAR";
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 40) private PaymentStatus status = PaymentStatus.PENDING;
    @Column(name = "provider_reference", length = 255) private String providerReference;
    @Column(name = "proof_of_payment_path", length = 500) private String proofOfPaymentPath;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "verified_by") private User verifiedBy;
    @Column(name = "verified_at") private LocalDateTime verifiedAt;
    @Column(name = "verification_notes", length = 2000) private String verificationNotes;
    @Column(name = "failure_reason", length = 2000) private String failureReason;
    @Column(name = "created_at", nullable = false) private LocalDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private LocalDateTime updatedAt;
    protected Payment() {}
    public Payment(Invoice invoice, PaymentProvider provider, PaymentMethod method) {
        this.invoice = invoice;
        this.student = invoice.getStudent();
        this.course = invoice.getCourse();
        this.provider = provider;
        this.method = method;
        this.amount = invoice.getAmount();
        this.currencyCode = invoice.getCurrencyCode();
        this.status = PaymentStatus.PENDING;
    }
    @PrePersist void onCreate() { publicId = UUID.randomUUID(); createdAt = LocalDateTime.now(); updatedAt = createdAt; }
    @PreUpdate void onUpdate() { updatedAt = LocalDateTime.now(); }
    public void submitManualProof(String proofOfPaymentPath) {
        this.proofOfPaymentPath = proofOfPaymentPath;
        this.status = PaymentStatus.AWAITING_VERIFICATION;
        this.failureReason = null;
    }
    public void markProcessing(String providerReference) {
        this.providerReference = providerReference;
        this.status = PaymentStatus.PROCESSING;
        this.failureReason = null;
    }
    public void markSuccessful(String providerReference) {
        if (providerReference != null && !providerReference.isBlank()) this.providerReference = providerReference;
        this.status = PaymentStatus.SUCCESS;
        this.failureReason = null;
    }
    public void markFailed(String reason) {
        this.status = PaymentStatus.FAILED;
        this.failureReason = reason;
    }
    public void markCancelled(String reason) {
        this.status = PaymentStatus.CANCELLED;
        this.failureReason = reason;
    }
    public void verify(User verifier, String notes) {
        this.verifiedBy = verifier;
        this.verifiedAt = LocalDateTime.now();
        this.verificationNotes = notes;
        markSuccessful(this.providerReference);
    }
    public void reject(User verifier, String notes) {
        this.verifiedBy = verifier;
        this.verifiedAt = LocalDateTime.now();
        this.verificationNotes = notes;
        markFailed(notes == null || notes.isBlank() ? "Manual payment proof was rejected." : notes);
    }
    public Long getId() { return id; }
    public UUID getPublicId() { return publicId; }
    public Invoice getInvoice() { return invoice; }
    public User getStudent() { return student; }
    public Course getCourse() { return course; }
    public PaymentProvider getProvider() { return provider; }
    public PaymentMethod getMethod() { return method; }
    public BigDecimal getAmount() { return amount; }
    public String getCurrencyCode() { return currencyCode; }
    public PaymentStatus getStatus() { return status; }
    public String getProviderReference() { return providerReference; }
    public String getProofOfPaymentPath() { return proofOfPaymentPath; }
    public User getVerifiedBy() { return verifiedBy; }
    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public String getVerificationNotes() { return verificationNotes; }
    public String getFailureReason() { return failureReason; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
