package com.thosem.abiijava.repository.verification;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.verification.VerificationCode;
import com.thosem.abiijava.enums.VerificationPurpose;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VerificationCodeRepository extends JpaRepository<VerificationCode, Long> {

    Optional<VerificationCode> findFirstByUserAndPurposeOrderByCreatedAtDesc(User user, VerificationPurpose purpose);
}
