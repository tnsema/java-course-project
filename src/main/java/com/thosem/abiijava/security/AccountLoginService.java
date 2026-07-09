package com.thosem.abiijava.security;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.repository.auth.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import com.thosem.abiijava.service.security.SecurityAuditService;

@Service
public class AccountLoginService {

    private final UserRepository userRepository;
    private final int maximumAttempts;
    private final int lockMinutes;
    private final SecurityAuditService auditService;

    public AccountLoginService(
            UserRepository userRepository,
            SecurityAuditService auditService,
            @Value("${app.security.login.max-attempts:5}") int maximumAttempts,
            @Value("${app.security.login.lock-minutes:15}") int lockMinutes
    ) {
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.maximumAttempts = maximumAttempts;
        this.lockMinutes = lockMinutes;
    }

    @Transactional
    public void recordFailure(String rawEmail, String remoteAddress) {
        String email = normalizeEmail(rawEmail);
        var user = userRepository.findWithLockByEmail(email);
        user.ifPresent(value -> {
            value.recordFailedLogin(maximumAttempts, LocalDateTime.now().plusMinutes(lockMinutes));
            userRepository.save(value);
        });
        auditService.record("LOGIN", "FAILURE", null,
                user.map(com.thosem.abiijava.entity.auth.User::getPublicId).orElse(null),
                "ip=" + safeAddress(remoteAddress));
    }

    @Transactional
    public void recordSuccess(String rawEmail, String remoteAddress) {
        String email = normalizeEmail(rawEmail);
        userRepository.findWithLockByEmail(email).ifPresent(user -> {
            user.recordSuccessfulLogin(LocalDateTime.now());
            userRepository.save(user);
            auditService.success("LOGIN", user.getPublicId(), "ip=" + safeAddress(remoteAddress));
        });
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    private String safeAddress(String address) {
        return address == null ? "unknown" : address.replaceAll("[^0-9a-fA-F:.,]", "");
    }
}
