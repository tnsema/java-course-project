package com.thosem.abiijava.service.instructor;

import com.thosem.abiijava.dto.instructor.InstructorApplicationRequest;
import com.thosem.abiijava.dto.instructor.InstructorApplicationResponse;
import com.thosem.abiijava.entity.auth.Profile;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.instructor.AccountSetupToken;
import com.thosem.abiijava.entity.instructor.InstructorApplication;
import com.thosem.abiijava.enums.instructor.InstructorApplicationStatus;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.DuplicateResourceException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.ProfileRepository;
import com.thosem.abiijava.repository.auth.RoleRepository;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.repository.instructor.AccountSetupTokenRepository;
import com.thosem.abiijava.repository.instructor.InstructorApplicationRepository;
import com.thosem.abiijava.service.notification.NotificationService;
import com.thosem.abiijava.service.preference.UserPreferenceService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.access.prepost.PreAuthorize;
import com.thosem.abiijava.service.security.SecurityAuditService;
import com.thosem.abiijava.service.security.PasswordPolicyService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class InstructorApplicationService {
    private static final EnumSet<InstructorApplicationStatus> ACTIVE_STATUSES =
            EnumSet.complementOf(EnumSet.of(
                    InstructorApplicationStatus.REJECTED,
                    InstructorApplicationStatus.WITHDRAWN
            ));

    private final InstructorApplicationRepository applicationRepository;
    private final AccountSetupTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final RoleRepository roleRepository;
    private final NotificationService notificationService;
    private final InstructorApplicantEmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final UserPreferenceService userPreferenceService;
    private final SecureRandom secureRandom = new SecureRandom();
    private final int setupTokenHours;
    private final int applicantTokenHours;
    private final SecurityAuditService auditService;
    private final PasswordPolicyService passwordPolicyService;

    public InstructorApplicationService(
            InstructorApplicationRepository applicationRepository,
            AccountSetupTokenRepository tokenRepository,
            UserRepository userRepository,
            ProfileRepository profileRepository,
            RoleRepository roleRepository,
            NotificationService notificationService,
            InstructorApplicantEmailService emailService,
            PasswordEncoder passwordEncoder,
            UserPreferenceService userPreferenceService,
            SecurityAuditService auditService,
            PasswordPolicyService passwordPolicyService,
            @Value("${app.instructor.setup-token-hours:24}") int setupTokenHours,
            @Value("${app.instructor.applicant-token-hours:72}") int applicantTokenHours
    ) {
        this.applicationRepository = applicationRepository;
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.roleRepository = roleRepository;
        this.notificationService = notificationService;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
        this.userPreferenceService = userPreferenceService;
        this.auditService = auditService;
        this.passwordPolicyService = passwordPolicyService;
        this.setupTokenHours = setupTokenHours;
        this.applicantTokenHours = applicantTokenHours;
    }

    @Transactional
    public InstructorApplicationResponse submit(InstructorApplicationRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (applicationRepository.existsByEmailAndStatusIn(email, ACTIVE_STATUSES)) {
            throw new DuplicateResourceException("An active instructor application already exists for this email.");
        }
        String applicantToken = generateToken();
        InstructorApplication application = applicationRepository.save(new InstructorApplication(
                clean(request.getFirstName()), cleanNullable(request.getMiddleName()),
                clean(request.getLastName()), email, cleanNullable(request.getPhone()),
                clean(request.getBio()), clean(request.getExpertise()), clean(request.getMotivation()),
                hash(applicantToken), LocalDateTime.now().plusHours(applicantTokenHours)
        ));
        userRepository.findDistinctByRolesNameIn(List.of("ADMIN", "ROOT"))
                .forEach(admin -> notificationService.notifyInApp(
                        admin, "New instructor application",
                        application.getFirstName() + " " + application.getLastName() + " submitted an application."
                ));
        emailService.acknowledge(email, application.getFirstName(), application.getPublicId(), applicantToken);
        return InstructorApplicationResponse.from(application);
    }

    @Transactional(readOnly = true)
    public List<InstructorApplicationResponse> findAll() {
        return applicationRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(InstructorApplicationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public InstructorApplicationResponse find(UUID publicId) {
        return InstructorApplicationResponse.from(findApplication(publicId));
    }

    @Transactional(readOnly = true)
    public InstructorApplicationRequest loadForResubmission(UUID publicId, String rawToken) {
        InstructorApplication application = findApplication(publicId);
        verifyApplicantAccess(application, rawToken);
        if (application.getStatus() != InstructorApplicationStatus.MORE_INFORMATION_REQUIRED) {
            throw new BadRequestException("This application is not awaiting more information.");
        }
        InstructorApplicationRequest request = new InstructorApplicationRequest();
        request.setFirstName(application.getFirstName());
        request.setMiddleName(application.getMiddleName());
        request.setLastName(application.getLastName());
        request.setEmail(application.getEmail());
        request.setPhone(application.getPhone());
        request.setBio(application.getBio());
        request.setExpertise(application.getExpertise());
        request.setMotivation(application.getMotivation());
        return request;
    }

    @Transactional
    public void resubmit(UUID publicId, String rawToken, InstructorApplicationRequest request) {
        InstructorApplication application = findLockedApplication(publicId);
        verifyApplicantAccess(application, rawToken);
        if (!application.getEmail().equalsIgnoreCase(request.getEmail().trim())) {
            throw new BadRequestException("The application email cannot be changed.");
        }
        try {
            application.resubmit(
                    clean(request.getFirstName()), cleanNullable(request.getMiddleName()),
                    clean(request.getLastName()), cleanNullable(request.getPhone()),
                    clean(request.getBio()), clean(request.getExpertise()), clean(request.getMotivation()));
            application.consumeApplicantToken();
        } catch (IllegalStateException ex) {
            throw new BadRequestException(ex.getMessage());
        }
        applicationRepository.save(application);
        userRepository.findDistinctByRolesNameIn(List.of("ADMIN", "ROOT"))
                .forEach(admin -> notificationService.notifyInApp(
                        admin, "Instructor application resubmitted",
                        application.getFirstName() + " " + application.getLastName() + " supplied more information."
                ));
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN','ROOT')")
    public void approve(UUID publicId, User reviewer, String notes) {
        InstructorApplication application = findLockedApplication(publicId);
        if (userRepository.existsByEmail(application.getEmail())) {
            throw new DuplicateResourceException("A user account already exists for this email.");
        }
        var instructorRole = roleRepository.findByName("INSTRUCTOR")
                .orElseThrow(() -> new ResourceNotFoundException("INSTRUCTOR role is missing."));
        User user = User.pendingAccountSetup(application.getEmail(), application.getPhone());
        user.addRole(instructorRole);
        user = userRepository.save(user);
        profileRepository.save(new Profile(
                user, application.getFirstName(), application.getMiddleName(), application.getLastName()));
        userPreferenceService.createDefaultPreferences(user);

        String rawToken = generateToken();
        tokenRepository.save(new AccountSetupToken(
                user, hash(rawToken), LocalDateTime.now().plusHours(setupTokenHours)));
        try {
            application.approve(reviewer, notes);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            throw new BadRequestException(ex.getMessage());
        }
        applicationRepository.save(application);
        notificationService.notifyInApp(
                user, "Instructor application approved",
                "Your application was approved. Complete account setup using the link sent to your email.");
        emailService.sendAccountSetup(application.getEmail(), application.getFirstName(), rawToken);
        auditService.success("INSTRUCTOR_APPLICATION_APPROVED", user.getPublicId(),
                "application=" + application.getPublicId());
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN','ROOT')")
    public void reject(UUID publicId, User reviewer, String notes) {
        InstructorApplication application = findLockedApplication(publicId);
        try {
            application.reject(reviewer, notes);
        } catch (IllegalArgumentException | IllegalStateException ex) {
            throw new BadRequestException(ex.getMessage());
        }
        applicationRepository.save(application);
        emailService.reject(application.getEmail(), application.getFirstName(), application.getReviewNotes());
        auditService.success("INSTRUCTOR_APPLICATION_REJECTED", application.getPublicId(), null);
    }

    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN','ROOT')")
    public void requestMoreInformation(UUID publicId, User reviewer, String notes) {
        InstructorApplication application = findLockedApplication(publicId);
        String applicantToken = generateToken();
        try {
            application.requestMoreInformation(reviewer, notes);
            application.rotateApplicantToken(
                    hash(applicantToken), LocalDateTime.now().plusHours(applicantTokenHours));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            throw new BadRequestException(ex.getMessage());
        }
        applicationRepository.save(application);
        emailService.requestMoreInformation(application.getEmail(), application.getFirstName(),
                application.getReviewNotes(), application.getPublicId(), applicantToken);
        auditService.success("INSTRUCTOR_MORE_INFORMATION_REQUESTED", application.getPublicId(), null);
    }

    @Transactional
    public void completeAccountSetup(String rawToken, String password, String confirmPassword) {
        if (rawToken == null || rawToken.length() > 200) throw new BadRequestException("Invalid setup link.");
        passwordPolicyService.validate(password, tokenUserEmail(rawToken));
        if (!password.equals(confirmPassword)) throw new BadRequestException("Passwords do not match.");
        AccountSetupToken token = tokenRepository.findByTokenHash(hash(rawToken))
                .filter(value -> value.isUsable(LocalDateTime.now()))
                .orElseThrow(() -> new BadRequestException("The setup link is invalid or has expired."));
        token.getUser().completeAccountSetup(passwordEncoder.encode(password), LocalDateTime.now());
        userRepository.save(token.getUser());
        token.markUsed(LocalDateTime.now());
        tokenRepository.save(token);
        auditService.success("INSTRUCTOR_ACCOUNT_SETUP_COMPLETED",
                token.getUser().getPublicId(), null);
    }

    private String tokenUserEmail(String rawToken) {
        if (rawToken == null || rawToken.length() > 200) {
            throw new BadRequestException("Invalid setup link.");
        }
        return tokenRepository.findByTokenHash(hash(rawToken))
                .map(value -> value.getUser().getEmail())
                .orElse(null);
    }

    private InstructorApplication findApplication(UUID id) {
        return applicationRepository.findByPublicId(id)
                .orElseThrow(() -> new ResourceNotFoundException("Instructor application not found."));
    }
    private InstructorApplication findLockedApplication(UUID id) {
        return applicationRepository.findWithLockByPublicId(id)
                .orElseThrow(() -> new ResourceNotFoundException("Instructor application not found."));
    }
    private String generateToken() {
        byte[] bytes = new byte[32]; secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    private void verifyApplicantAccess(InstructorApplication application, String rawToken) {
        if (rawToken == null || rawToken.length() > 200 ||
                !application.applicantTokenMatches(hash(rawToken), LocalDateTime.now())) {
            throw new BadRequestException("The application link is invalid.");
        }
    }
    private String hash(String value) {
        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
    private String clean(String value) { return value.trim(); }
    private String cleanNullable(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
