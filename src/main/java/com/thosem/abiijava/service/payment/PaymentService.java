package com.thosem.abiijava.service.payment;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.payment.Invoice;
import com.thosem.abiijava.entity.payment.Payment;
import com.thosem.abiijava.enums.payment.InvoiceStatus;
import com.thosem.abiijava.enums.payment.PaymentMethod;
import com.thosem.abiijava.enums.payment.PaymentProvider;
import com.thosem.abiijava.enums.payment.PaymentStatus;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.PaymentException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.payment.PaymentRepository;
import com.thosem.abiijava.service.learning.EnrollmentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentService {
    private final InvoiceService invoices;
    private final PaymentRepository payments;
    private final EnrollmentService enrollments;
    private final Map<PaymentProvider, PaymentProcessor> processors;
    private final PaypalPaymentProcessor paypalProcessor;

    public PaymentService(InvoiceService invoices, PaymentRepository payments, EnrollmentService enrollments,
                          List<PaymentProcessor> paymentProcessors, PaypalPaymentProcessor paypalProcessor) {
        this.invoices = invoices;
        this.payments = payments;
        this.enrollments = enrollments;
        this.paypalProcessor = paypalProcessor;
        this.processors = new EnumMap<>(PaymentProvider.class);
        paymentProcessors.forEach(processor -> this.processors.put(processor.provider(), processor));
    }

    public Invoice pendingInvoice(User student, Course course) {
        return invoices.getOrCreatePending(student, course);
    }

    public List<Payment> coursePayments(User student, Course course) {
        return payments.findByStudentAndCourseOrderByCreatedAtDesc(student, course);
    }

    @Transactional
    public PaymentStartResult startPaypal(User student, Course course, String returnUrl, String cancelUrl) {
        Invoice invoice = invoices.getOrCreatePending(student, course);
        ensurePayable(invoice);
        Payment payment = payments.findFirstByInvoiceAndProviderAndStatusInOrderByCreatedAtDesc(
                        invoice, PaymentProvider.PAYPAL, List.of(PaymentStatus.PENDING, PaymentStatus.PROCESSING))
                .orElseGet(() -> payments.save(new Payment(invoice, PaymentProvider.PAYPAL, PaymentMethod.PAYPAL)));
        PaymentProcessor processor = processors.get(PaymentProvider.PAYPAL);
        if (processor == null) throw new PaymentException("PayPal is not available.");
        PaymentStartResult result = processor.start(payment, returnUrl, cancelUrl);
        payment.markProcessing(result.providerReference());
        payments.save(payment);
        return result;
    }

    @Transactional
    public Payment capturePaypal(User student, String orderId) {
        if (orderId == null || orderId.isBlank()) throw new BadRequestException("Missing PayPal order reference.");
        Payment payment = payments.findByProviderAndProviderReference(PaymentProvider.PAYPAL, orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found."));
        requirePaymentOwner(student, payment);
        if (payment.getStatus() == PaymentStatus.SUCCESS) return payment;
        String captureId = paypalProcessor.capture(orderId, payment.getPublicId() + "-capture");
        completePayment(payment, captureId);
        return payment;
    }

    @Transactional
    public Payment cancelPaypal(User student, String orderId) {
        if (orderId == null || orderId.isBlank()) throw new BadRequestException("Missing PayPal order reference.");
        Payment payment = payments.findByProviderAndProviderReference(PaymentProvider.PAYPAL, orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found."));
        requirePaymentOwner(student, payment);
        if (payment.getStatus() == PaymentStatus.PROCESSING || payment.getStatus() == PaymentStatus.PENDING) {
            payment.markCancelled("The PayPal checkout was cancelled.");
        }
        return payment;
    }

    @Transactional
    public Payment verifyManual(UUID paymentPublicId, User verifier, String notes) {
        Payment payment = payment(paymentPublicId);
        if (payment.getProvider() != PaymentProvider.MANUAL) throw new BadRequestException("Only manual payments require verification.");
        if (payment.getStatus() != PaymentStatus.AWAITING_VERIFICATION) throw new BadRequestException("Payment is not awaiting verification.");
        payment.verify(verifier, notes);
        completePayment(payment, payment.getProviderReference());
        return payment;
    }

    @Transactional
    public Payment rejectManual(UUID paymentPublicId, User verifier, String notes) {
        Payment payment = payment(paymentPublicId);
        if (payment.getProvider() != PaymentProvider.MANUAL) throw new BadRequestException("Only manual payments can be rejected here.");
        if (payment.getStatus() != PaymentStatus.AWAITING_VERIFICATION) throw new BadRequestException("Payment is not awaiting verification.");
        payment.reject(verifier, notes);
        return payment;
    }

    public Payment payment(UUID publicId) {
        return payments.findByPublicId(publicId).orElseThrow(() -> new ResourceNotFoundException("Payment not found."));
    }

    public List<Payment> awaitingManualVerification() {
        return payments.findByStatusOrderByCreatedAtDesc(PaymentStatus.AWAITING_VERIFICATION);
    }

    public long awaitingManualVerificationCount() {
        return payments.countByStatus(PaymentStatus.AWAITING_VERIFICATION);
    }

    private void completePayment(Payment payment, String providerReference) {
        payment.markSuccessful(providerReference);
        Invoice invoice = payment.getInvoice();
        if (!invoice.isPaid()) {
            invoice.markPaid(LocalDateTime.now());
        }
        enrollments.activate(payment.getStudent(), payment.getCourse());
    }

    private void ensurePayable(Invoice invoice) {
        if (invoice.getStatus() == InvoiceStatus.PAID) throw new BadRequestException("This invoice has already been paid.");
        if (invoice.getAmount().signum() <= 0) throw new BadRequestException("This course does not require payment.");
    }

    private void requirePaymentOwner(User student, Payment payment) {
        if (!payment.getStudent().getId().equals(student.getId())) {
            throw new BadRequestException("Payment does not belong to the current student.");
        }
    }
}
