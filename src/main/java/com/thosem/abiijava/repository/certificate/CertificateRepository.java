package com.thosem.abiijava.repository.certificate;

import com.thosem.abiijava.entity.certificate.Certificate;
import com.thosem.abiijava.entity.auth.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {
    Optional<Certificate> findByPublicId(UUID publicId);
    long countByStudent(User student);
}
