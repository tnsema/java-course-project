package com.thosem.abiijava.service.payment;

import com.thosem.abiijava.config.PaymentProperties;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.payment.Invoice;
import com.thosem.abiijava.enums.payment.InvoiceStatus;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.payment.InvoiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
public class InvoiceService {
    private final InvoiceRepository invoices;
    private final PaymentProperties properties;

    public InvoiceService(InvoiceRepository invoices, PaymentProperties properties) {
        this.invoices = invoices;
        this.properties = properties;
    }

    @Transactional
    public Invoice getOrCreatePending(User student, Course course) {
        return invoices.findFirstByStudentAndCourseAndStatusInOrderByCreatedAtDesc(student, course, List.of(InvoiceStatus.PENDING))
                .orElseGet(() -> invoices.save(new Invoice(
                        nextInvoiceNumber(student, course),
                        student,
                        course,
                        course.getPrice(),
                        course.getCurrencyCode(),
                        LocalDateTime.now().plusDays(Math.max(1, properties.getManual().getInvoiceDueDays()))
                )));
    }

    public Invoice byPublicId(UUID publicId) {
        return invoices.findByPublicId(publicId).orElseThrow(() -> new ResourceNotFoundException("Invoice not found."));
    }

    private String nextInvoiceNumber(User student, Course course) {
        return "INV-" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + "-" + student.getId() + "-" + course.getId();
    }
}
