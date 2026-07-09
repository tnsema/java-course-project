package com.thosem.abiijava.service.admin;

import com.thosem.abiijava.dto.admin.CreateAdminRequest;
import com.thosem.abiijava.entity.auth.Profile;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.DuplicateResourceException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.ProfileRepository;
import com.thosem.abiijava.repository.auth.RoleRepository;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.security.SessionRevocationService;
import com.thosem.abiijava.service.notification.NotificationService;
import com.thosem.abiijava.service.preference.UserPreferenceService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import com.thosem.abiijava.service.security.SecurityAuditService;
import com.thosem.abiijava.service.security.PasswordPolicyService;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;

@Service
public class AdminProvisioningService {
    private static final char[] PASSWORD_CHARACTERS =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%".toCharArray();
    private static final int TEMPORARY_PASSWORD_LENGTH = 24;

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserPreferenceService preferenceService;
    private final NotificationService notificationService;
    private final AdminWelcomeEmailService emailService;
    private final SessionRevocationService sessionRevocationService;
    private final SecureRandom secureRandom = new SecureRandom();
    private final int temporaryPasswordHours;
    private final SecurityAuditService auditService;
    private final PasswordPolicyService passwordPolicyService;

    public AdminProvisioningService(
            UserRepository userRepository, ProfileRepository profileRepository,
            RoleRepository roleRepository, PasswordEncoder passwordEncoder,
            UserPreferenceService preferenceService, NotificationService notificationService,
            AdminWelcomeEmailService emailService, SessionRevocationService sessionRevocationService,
            SecurityAuditService auditService,
            PasswordPolicyService passwordPolicyService,
            @Value("${app.admin.temporary-password-hours:24}") int temporaryPasswordHours
    ) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.preferenceService = preferenceService;
        this.notificationService = notificationService;
        this.emailService = emailService;
        this.sessionRevocationService = sessionRevocationService;
        this.temporaryPasswordHours = temporaryPasswordHours;
        this.auditService = auditService;
        this.passwordPolicyService = passwordPolicyService;
    }

    @Transactional
    @PreAuthorize("hasRole('ROOT')")
    public User createAdmin(CreateAdminRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        String phone = cleanNullable(request.getPhone());
        String firstName = clean(request.getFirstName());
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("A user already exists for this email.");
        }
        if (phone != null && userRepository.existsByPhone(phone)) {
            throw new DuplicateResourceException("A user already exists for this phone number.");
        }
        var adminRole = roleRepository.findByName("ADMIN")
                .orElseThrow(() -> new ResourceNotFoundException("ADMIN role is missing."));
        String temporaryPassword = generateTemporaryPassword();
        User user = new User(email, phone, passwordEncoder.encode(temporaryPassword));
        user.addRole(adminRole);
        LocalDateTime now = LocalDateTime.now();
        user.provisionAdminAccount(now, now.plusHours(temporaryPasswordHours));
        user = userRepository.save(user);
        profileRepository.save(new Profile(
                user, firstName, cleanNullable(request.getMiddleName()),
                clean(request.getLastName())));
        preferenceService.createDefaultPreferences(user);
        notificationService.notifyInApp(
                user, "Administrator account created",
                "Replace your temporary password before using administrator features.");
        emailService.sendWelcome(email, firstName, temporaryPassword);
        auditService.success("ADMIN_ACCOUNT_CREATED", user.getPublicId(), null);
        return user;
    }

    @Transactional
    public void changeInitialPassword(User user, String currentPassword,
                                      String newPassword, String confirmPassword) {
        if (!user.isPasswordChangeRequired()) {
            throw new BadRequestException("A forced password change is not required.");
        }
        if (user.isTemporaryPasswordExpired(LocalDateTime.now())) {
            throw new BadRequestException("The temporary password has expired. Contact a ROOT user.");
        }
        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BadRequestException("The temporary password is incorrect.");
        }
        passwordPolicyService.validate(newPassword, user.getEmail());
        if (!newPassword.equals(confirmPassword)) {
            throw new BadRequestException("Passwords do not match.");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new BadRequestException("Choose a password different from the temporary password.");
        }
        user.completeRequiredPasswordChange(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        sessionRevocationService.expireAllSessions(user.getEmail());
        auditService.success("ADMIN_INITIAL_PASSWORD_CHANGED", user.getPublicId(), null);
    }

    private String generateTemporaryPassword() {
        char[] value = new char[TEMPORARY_PASSWORD_LENGTH];
        for (int i = 0; i < value.length; i++) {
            value[i] = PASSWORD_CHARACTERS[secureRandom.nextInt(PASSWORD_CHARACTERS.length)];
        }
        return new String(value);
    }
    private String clean(String value) { return value.trim(); }
    private String cleanNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
