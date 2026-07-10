package com.thosem.abiijava.repository.certificate;

import com.thosem.abiijava.entity.certificate.Certificate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {
    Optional<Certificate> findByPublicId(UUID publicId);
}
