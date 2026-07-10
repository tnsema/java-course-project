package com.thosem.abiijava.repository.payment;

import com.thosem.abiijava.entity.payment.Invoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {
    Optional<Invoice> findByPublicId(UUID publicId);
}
