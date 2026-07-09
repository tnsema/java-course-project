package com.thosem.abiijava.service.verification;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.verification.VerificationCode;
import com.thosem.abiijava.enums.NotificationChannel;
import com.thosem.abiijava.enums.NotificationDeliveryMode;
import com.thosem.abiijava.enums.PreferredCommunicationChannel;
import com.thosem.abiijava.enums.VerificationPurpose;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.repository.preference.UserPreferenceRepository;
import com.thosem.abiijava.repository.verification.VerificationCodeRepository;
import com.thosem.abiijava.service.notification.NotificationService;
import com.thosem.abiijava.security.SessionRevocationService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;
import com.thosem.abiijava.service.security.SecurityAuditService;
import com.thosem.abiijava.service.security.PasswordPolicyService;

@Service
public class VerificationCodeService {

    private static final int CODE_BOUND = 1_000_000;
    private final SecureRandom secureRandom = new SecureRandom();
    private final VerificationCodeRepository verificationCodeRepository;
    private final UserRepository userRepository;
    private final UserPreferenceRepository userPreferenceRepository;
    private final NotificationService notificationService;
    private final PasswordEncoder passwordEncoder;
    private final int codeTtlMinutes;
    private final int resendCooldownSeconds;
    private final int maxAttempts;
    private final SessionRevocationService sessionRevocationService;
    private final SecurityAuditService auditService;
    private final PasswordPolicyService passwordPolicyService;

    public VerificationCodeService(
            VerificationCodeRepository verificationCodeRepository,
            UserRepository userRepository,
            UserPreferenceRepository userPreferenceRepository,
            NotificationService notificationService,
            SessionRevocationService sessionRevocationService,
            SecurityAuditService auditService,
            PasswordPolicyService passwordPolicyService,
            PasswordEncoder passwordEncoder,
            @Value("${app.verification.code-ttl-minutes:15}") int codeTtlMinutes,
            @Value("${app.verification.resend-cooldown-seconds:60}") int resendCooldownSeconds,
            @Value("${app.verification.max-attempts:5}") int maxAttempts
    ) {
        this.verificationCodeRepository = verificationCodeRepository;
        this.userRepository = userRepository;
        this.userPreferenceRepository = userPreferenceRepository;
        this.notificationService = notificationService;
        this.sessionRevocationService = sessionRevocationService;
        this.auditService = auditService;
        this.passwordPolicyService = passwordPolicyService;
        this.passwordEncoder = passwordEncoder;
        this.codeTtlMinutes = codeTtlMinutes;
        this.resendCooldownSeconds = resendCooldownSeconds;
        this.maxAttempts = maxAttempts;
    }

    @Transactional
    public boolean sendEmailVerificationCode(User user) {
        return issueCode(
                user,
                VerificationPurpose.EMAIL_VERIFICATION,
                NotificationChannel.EMAIL,
                "Verify your ABII email",
                "Use this code to verify your email address:"
        );
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public void verifyEmail(User user, String code) {
        verifyCode(user, VerificationPurpose.EMAIL_VERIFICATION, code);
        user.markEmailVerified(LocalDateTime.now());
        userRepository.save(user);
        auditService.success("EMAIL_VERIFIED", user.getPublicId(), null);
    }

    @Transactional
    public void sendPhoneVerificationCode(User user) {
        if (!StringUtils.hasText(user.getPhone())) {
            throw new BadRequestException("Add a phone number before requesting phone verification.");
        }
        issueCode(
                user,
                VerificationPurpose.PHONE_VERIFICATION,
                NotificationChannel.SMS,
                "Verify your ABII phone",
                "Use this code to verify your phone number:"
        );
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public void verifyPhone(User user, String code) {
        verifyCode(user, VerificationPurpose.PHONE_VERIFICATION, code);
        user.markPhoneVerified(LocalDateTime.now());
        userRepository.save(user);
    }

    @Transactional
    public void sendPasswordResetCode(String identifier) {
        findByIdentifier(identifier)
                .filter(user -> user.getEmailVerifiedAt() != null)
                .ifPresent(user -> issueCode(
                user,
                VerificationPurpose.PASSWORD_RESET,
                resolvePreferredChannel(user),
                "Reset your ABII password",
                "Use this code to reset your password:"
        ));
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public void resetPassword(String identifier, String code, String newPassword, String confirmPassword) {
        User user = findByIdentifier(identifier)
                .orElseThrow(() -> new BadRequestException("The reset code is invalid or has expired."));
        updatePasswordAfterCode(user, VerificationPurpose.PASSWORD_RESET, code, newPassword, confirmPassword);
        sessionRevocationService.expireAllSessions(user.getEmail());
        auditService.success("PASSWORD_RESET_COMPLETED", user.getPublicId(), null);
    }

    @Transactional
    public void sendPasswordUpdateCode(User user) {
        issueCode(
                user,
                VerificationPurpose.PASSWORD_UPDATE,
                resolvePreferredChannel(user),
                "Confirm your ABII password update",
                "Use this code to update your password:"
        );
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public void updatePassword(User user, String currentPassword, String code, String newPassword, String confirmPassword) {
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect.");
        }
        updatePasswordAfterCode(user, VerificationPurpose.PASSWORD_UPDATE, code, newPassword, confirmPassword);
        sessionRevocationService.expireAllSessions(user.getEmail());
        auditService.success("PASSWORD_CHANGED", user.getPublicId(), null);
    }

    private void updatePasswordAfterCode(
            User user,
            VerificationPurpose purpose,
            String code,
            String newPassword,
            String confirmPassword
    ) {
        passwordPolicyService.validate(newPassword, user.getEmail());
        if (!newPassword.equals(confirmPassword)) {
            throw new BadRequestException("Passwords do not match.");
        }

        verifyCode(user, purpose, code);
        user.updatePasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    private boolean issueCode(
            User user,
            VerificationPurpose purpose,
            NotificationChannel channel,
            String title,
            String intro
    ) {
        LocalDateTime now = LocalDateTime.now();
        verificationCodeRepository.findFirstByUserAndPurposeOrderByCreatedAtDesc(user, purpose)
                .ifPresent(previousCode -> enforceResendCooldown(previousCode, now));

        String targetAddress = resolveTargetAddress(user, channel);
        if (!StringUtils.hasText(targetAddress)) {
            throw new BadRequestException("No address is available for " + channel.name().toLowerCase() + " delivery.");
        }

        String code = generateCode();
        verificationCodeRepository.save(new VerificationCode(
                user,
                purpose,
                channel,
                passwordEncoder.encode(code),
                targetAddress,
                now.plusMinutes(codeTtlMinutes)
        ));

        var notification = notificationService.sendSecurityCode(
                user,
                channel,
                title,
                intro,
                code,
                codeTtlMinutes
        );
        return notification.getStatus() == com.thosem.abiijava.enums.NotificationStatus.SENT;
    }

    private void verifyCode(User user, VerificationPurpose purpose, String code) {
        if (!StringUtils.hasText(code) || !code.matches("\\d{6}")) {
            throw new BadRequestException("Enter the 6 digit verification code.");
        }

        LocalDateTime now = LocalDateTime.now();
        VerificationCode matchingCode = verificationCodeRepository
                .findFirstByUserAndPurposeOrderByCreatedAtDesc(user, purpose)
                .filter(verificationCode -> verificationCode.isActive(now, maxAttempts))
                .orElseThrow(() -> new BadRequestException("The verification code is invalid or has expired."));

        if (!passwordEncoder.matches(code, matchingCode.getCodeHash())) {
            matchingCode.recordFailedAttempt(now, maxAttempts);
            verificationCodeRepository.save(matchingCode);
            int remainingAttempts = maxAttempts - matchingCode.getFailedAttempts();
            if (remainingAttempts <= 0) {
                throw new BadRequestException("Too many incorrect attempts. Request a new verification code.");
            }
            throw new BadRequestException("The verification code is invalid. " + remainingAttempts + " attempts remaining.");
        }

        matchingCode.markUsed(now);
        verificationCodeRepository.save(matchingCode);
    }

    private void enforceResendCooldown(VerificationCode previousCode, LocalDateTime now) {
        LocalDateTime nextAllowedAt = previousCode.getCreatedAt().plusSeconds(resendCooldownSeconds);
        if (nextAllowedAt.isAfter(now)) {
            long secondsRemaining = java.time.Duration.between(now, nextAllowedAt).toSeconds() + 1;
            throw new BadRequestException("Please wait " + secondsRemaining + " seconds before requesting another code.");
        }
    }

    private Optional<User> findByIdentifier(String identifier) {
        if (!StringUtils.hasText(identifier) || identifier.length() > 254) {
            return Optional.empty();
        }

        String value = identifier.trim();
        if (value.contains("@")) {
            return userRepository.findByEmail(value.toLowerCase(java.util.Locale.ROOT));
        }
        return userRepository.findByPhone(value);
    }

    private NotificationChannel resolvePreferredChannel(User user) {
        PreferredCommunicationChannel preferredChannel = userPreferenceRepository.findByUser(user)
                .map(preference -> preference.getCommunicationChannel())
                .orElse(PreferredCommunicationChannel.EMAIL);

        NotificationChannel channel = switch (preferredChannel) {
            case EMAIL -> NotificationChannel.EMAIL;
            case SMS -> NotificationChannel.SMS;
            case WHATSAPP -> NotificationChannel.WHATSAPP;
        };

        if ((channel == NotificationChannel.SMS || channel == NotificationChannel.WHATSAPP)
                && (!StringUtils.hasText(user.getPhone()) || user.getPhoneVerifiedAt() == null)) {
            return NotificationChannel.EMAIL;
        }

        return channel;
    }

    private String resolveTargetAddress(User user, NotificationChannel channel) {
        return switch (channel) {
            case EMAIL -> user.getEmail();
            case SMS, WHATSAPP -> user.getPhone();
            case IN_APP -> null;
        };
    }

    private String generateCode() {
        return String.format("%06d", secureRandom.nextInt(CODE_BOUND));
    }
}
