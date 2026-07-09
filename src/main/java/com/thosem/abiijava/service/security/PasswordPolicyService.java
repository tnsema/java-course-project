package com.thosem.abiijava.service.security;

import com.thosem.abiijava.exception.BadRequestException;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Set;

@Service
public class PasswordPolicyService {
    private static final Set<String> BLOCKED = Set.of(
            "password", "password123", "123456789012", "qwerty123456",
            "letmein123456", "admin123456", "welcome123456", "iloveyou123456"
    );

    public void validate(String password) {
        validate(password, null);
    }

    public void validate(String password, String identifier) {
        if (password == null || password.length() < 12 || password.length() > 128) {
            throw new BadRequestException("Password must be between 12 and 128 characters.");
        }
        String normalized = password.toLowerCase(Locale.ROOT);
        if (BLOCKED.contains(normalized)) {
            throw new BadRequestException("Choose a password that is not commonly compromised.");
        }
        if (identifier != null) {
            String localPart = identifier.toLowerCase(Locale.ROOT).split("@", 2)[0];
            if (localPart.length() >= 4 && normalized.contains(localPart)) {
                throw new BadRequestException("Password must not contain your email name.");
            }
        }
    }
}
