package com.thosem.abiijava.repository.security;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.security.MfaCredential;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;

public interface MfaCredentialRepository extends JpaRepository<MfaCredential, Long> {
    Optional<MfaCredential> findByUser(User user);
    boolean existsByUserAndEnabledTrue(User user);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<MfaCredential> findWithLockByUser(User user);
}
