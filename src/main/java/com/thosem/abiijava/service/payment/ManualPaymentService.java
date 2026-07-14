package com.thosem.abiijava.service.payment;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.payment.Invoice;
import com.thosem.abiijava.entity.payment.Payment;
import com.thosem.abiijava.enums.payment.PaymentMethod;
import com.thosem.abiijava.enums.payment.PaymentProvider;
import com.thosem.abiijava.enums.payment.PaymentStatus;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.repository.payment.PaymentRepository;
import com.thosem.abiijava.service.storage.FileStorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class ManualPaymentService {
    private final InvoiceService invoices;
    private final PaymentRepository payments;
    private final FileStorageService storage;

    public ManualPaymentService(InvoiceService invoices, PaymentRepository payments, FileStorageService storage) {
        this.invoices = invoices;
        this.payments = payments;
        this.storage = storage;
    }

    @Transactional
    public Payment submitProof(User student, Course course, MultipartFile proof) {
        if (proof == null || proof.isEmpty()) throw new BadRequestException("Upload proof of payment.");
        Invoice invoice = invoices.getOrCreatePending(student, course);
        Payment payment = payments.findFirstByInvoiceAndProviderAndStatusInOrderByCreatedAtDesc(
                        invoice,
                        PaymentProvider.MANUAL,
                        List.of(PaymentStatus.PENDING, PaymentStatus.AWAITING_VERIFICATION))
                .orElseGet(() -> new Payment(invoice, PaymentProvider.MANUAL, PaymentMethod.BANK_TRANSFER));
        payment.submitManualProof(storage.storePaymentProof(proof));
        return payments.save(payment);
    }
}
