package com.thosem.abiijava.repository.instructor;

import com.thosem.abiijava.entity.instructor.AccountSetupToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;

public interface AccountSetupTokenRepository extends JpaRepository<AccountSetupToken, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AccountSetupToken> findByTokenHash(String tokenHash);
}
