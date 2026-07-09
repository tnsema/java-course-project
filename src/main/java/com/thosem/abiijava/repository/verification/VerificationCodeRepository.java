package com.thosem.abiijava.repository.verification;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.verification.VerificationCode;
import com.thosem.abiijava.enums.VerificationPurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

import java.util.Optional;

public interface VerificationCodeRepository extends JpaRepository<VerificationCode, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<VerificationCode> findFirstByUserAndPurposeOrderByCreatedAtDesc(User user, VerificationPurpose purpose);
}
