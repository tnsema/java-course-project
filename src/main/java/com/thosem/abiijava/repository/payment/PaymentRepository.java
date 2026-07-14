package com.thosem.abiijava.repository.payment;

import com.thosem.abiijava.entity.payment.Payment;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.payment.Invoice;
import com.thosem.abiijava.enums.payment.PaymentProvider;
import com.thosem.abiijava.enums.payment.PaymentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    @EntityGraph(attributePaths = {"invoice", "student", "course", "verifiedBy"})
    Optional<Payment> findByPublicId(UUID publicId);
    Optional<Payment> findByProviderAndProviderReference(PaymentProvider provider, String providerReference);
    Optional<Payment> findFirstByInvoiceAndProviderAndStatusInOrderByCreatedAtDesc(Invoice invoice, PaymentProvider provider, Collection<PaymentStatus> statuses);
    List<Payment> findByStatusOrderByCreatedAtDesc(PaymentStatus status);
    List<Payment> findByStudentAndCourseOrderByCreatedAtDesc(User student, Course course);
    long countByStatus(PaymentStatus status);
}
