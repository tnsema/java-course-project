package com.thosem.abiijava.service.security;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.security.SecurityAuditEvent;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.repository.security.SecurityAuditEventRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class SecurityAuditService {
    private final SecurityAuditEventRepository repository;
    private final UserRepository userRepository;

    public SecurityAuditService(SecurityAuditEventRepository repository, UserRepository userRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void success(String eventType, UUID targetPublicId, String detail) {
        record(eventType, "SUCCESS", currentActorPublicId(), targetPublicId, detail);
    }

    @Transactional
    public void failure(String eventType, UUID targetPublicId, String detail) {
        record(eventType, "FAILURE", currentActorPublicId(), targetPublicId, detail);
    }

    @Transactional
    public void record(String eventType, String outcome, UUID actorPublicId,
                       UUID targetPublicId, String detail) {
        String safeDetail = detail == null ? null :
                detail.substring(0, Math.min(detail.length(), 500));
        repository.save(new SecurityAuditEvent(
                eventType, outcome, actorPublicId, targetPublicId, safeDetail));
    }

    private UUID currentActorPublicId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return null;
        }
        return userRepository.findByEmail(authentication.getName())
                .map(User::getPublicId)
                .orElse(null);
    }
}
