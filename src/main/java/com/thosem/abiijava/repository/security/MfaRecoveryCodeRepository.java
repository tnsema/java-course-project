package com.thosem.abiijava.repository.security;

import com.thosem.abiijava.entity.security.MfaCredential;
import com.thosem.abiijava.entity.security.MfaRecoveryCode;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MfaRecoveryCodeRepository extends JpaRepository<MfaRecoveryCode, Long> {
    List<MfaRecoveryCode> findByCredential(MfaCredential credential);
    Optional<MfaRecoveryCode> findByCredentialAndCodeHashAndUsedAtIsNull(
            MfaCredential credential, String codeHash);
    long countByCredentialAndUsedAtIsNull(MfaCredential credential);
    void deleteByCredential(MfaCredential credential);
}
