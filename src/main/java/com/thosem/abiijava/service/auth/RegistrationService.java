package com.thosem.abiijava.service.auth;

import com.thosem.abiijava.dto.auth.RegisterRequest;
import com.thosem.abiijava.entity.auth.Profile;
import com.thosem.abiijava.entity.auth.Role;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.DuplicateResourceException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.ProfileRepository;
import com.thosem.abiijava.repository.auth.RoleRepository;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.notification.NotificationService;
import com.thosem.abiijava.service.preference.UserPreferenceService;
import com.thosem.abiijava.service.verification.VerificationCodeService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.thosem.abiijava.service.security.SecurityAuditService;
import com.thosem.abiijava.service.security.PasswordPolicyService;

@Service
public class RegistrationService {

    private static final String STUDENT_ROLE = "STUDENT";

    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;
    private final UserPreferenceService userPreferenceService;
    private final VerificationCodeService verificationCodeService;
    private final SecurityAuditService auditService;
    private final PasswordPolicyService passwordPolicyService;

    public RegistrationService(
            UserRepository userRepository,
            ProfileRepository profileRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            NotificationService notificationService,
            UserPreferenceService userPreferenceService,
            VerificationCodeService verificationCodeService,
            SecurityAuditService auditService,
            PasswordPolicyService passwordPolicyService
    ) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.notificationService = notificationService;
        this.userPreferenceService = userPreferenceService;
        this.verificationCodeService = verificationCodeService;
        this.auditService = auditService;
        this.passwordPolicyService = passwordPolicyService;
    }

    @Transactional
    public RegistrationResult register(RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase(java.util.Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email already exists.");
        }

        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("Passwords do not match.");
        }
        passwordPolicyService.validate(request.getPassword(), email);

        Role studentRole = roleRepository.findByName(STUDENT_ROLE)
                .orElseThrow(() -> new ResourceNotFoundException("Default STUDENT role is missing."));

        User user = new User(
                email,
                null,
                passwordEncoder.encode(request.getPassword())
        );
        user.addRole(studentRole);

        User savedUser = userRepository.save(user);

        Profile profile = new Profile(
                savedUser,
                request.getFirstName().trim(),
                null,
                request.getLastName().trim()
        );
        profileRepository.save(profile);

        userPreferenceService.createDefaultPreferences(savedUser);
        notificationService.notifyInApp(savedUser, "Welcome to ABII", "Your ABII account has been created.");
        boolean verificationEmailSent = verificationCodeService.sendEmailVerificationCode(savedUser);
        auditService.success("STUDENT_REGISTERED", savedUser.getPublicId(), null);

        return new RegistrationResult(savedUser, verificationEmailSent);
    }

    public record RegistrationResult(User user, boolean verificationEmailSent) {}
}
