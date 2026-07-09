package com.thosem.abiijava;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.instructor.InstructorApplication;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.service.security.PasswordPolicyService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class SecurityDomainTests {

    private final PasswordPolicyService passwordPolicy = new PasswordPolicyService();

    @Test
    void temporaryAdminCredentialExpiresAndIsClearedAfterChange() {
        User user = new User("admin@example.com", null, "hash");
        LocalDateTime now = LocalDateTime.now();
        user.provisionAdminAccount(now.minusHours(2), now.minusHours(1));

        assertTrue(user.isPasswordChangeRequired());
        assertTrue(user.isTemporaryPasswordExpired(now));

        user.completeRequiredPasswordChange("new-hash");
        assertFalse(user.isPasswordChangeRequired());
        assertFalse(user.isTemporaryPasswordExpired(now));
    }

    @Test
    void applicantTokenExpiresAndCanBeConsumed() {
        String tokenHash = "a".repeat(64);
        InstructorApplication application = new InstructorApplication(
                "Ada", null, "Lovelace", "ada@example.com", null,
                "A sufficiently long professional biography for validation.",
                "Mathematics", "I want to teach and mentor ABII students.",
                tokenHash, LocalDateTime.now().plusHours(1));

        assertTrue(application.applicantTokenMatches(tokenHash, LocalDateTime.now()));
        assertFalse(application.applicantTokenMatches(tokenHash, LocalDateTime.now().plusHours(2)));

        application.consumeApplicantToken();
        assertFalse(application.applicantTokenMatches(tokenHash, LocalDateTime.now()));
    }

    @Test
    void passwordPolicyRejectsCommonAndIdentityBasedPasswords() {
        assertThrows(BadRequestException.class,
                () -> passwordPolicy.validate("password123", "user@example.com"));
        assertThrows(BadRequestException.class,
                () -> passwordPolicy.validate("user-is-awesome-2026", "user@example.com"));
        assertDoesNotThrow(() ->
                passwordPolicy.validate("Cedar-River-Quartz-9842", "user@example.com"));
    }
}
