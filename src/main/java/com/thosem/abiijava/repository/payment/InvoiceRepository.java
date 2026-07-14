package com.thosem.abiijava.repository.payment;

import com.thosem.abiijava.entity.payment.Invoice;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.enums.payment.InvoiceStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    @EntityGraph(attributePaths = {"student", "course"})
    Optional<Invoice> findByPublicId(UUID publicId);
    Optional<Invoice> findFirstByStudentAndCourseAndStatusInOrderByCreatedAtDesc(User student, Course course, Collection<InvoiceStatus> statuses);
    List<Invoice> findByStudentOrderByCreatedAtDesc(User student);
}
