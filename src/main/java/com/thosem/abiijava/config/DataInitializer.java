package com.thosem.abiijava.config;

import com.thosem.abiijava.entity.auth.Profile;
import com.thosem.abiijava.entity.auth.Role;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.repository.auth.ProfileRepository;
import com.thosem.abiijava.repository.auth.RoleRepository;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.preference.UserPreferenceService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final String ROOT_EMAIL = "root@abii.com";
    private static final String ROOT_PASSWORD = "PasswordPassword321!";
    private static final String ADMIN_EMAIL = "admin@abii.com";
    private static final String ADMIN_PASSWORD = "PasswordPassword321!";
    private static final String INSTRUCTOR_EMAIL = "instructor@abii.com";
    private static final String INSTRUCTOR_PASSWORD = "PasswordPassword321!";

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final ProfileRepository profileRepository;
    private final UserPreferenceService userPreferenceService;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            RoleRepository roleRepository,
            UserRepository userRepository,
            ProfileRepository profileRepository,
            UserPreferenceService userPreferenceService,
            PasswordEncoder passwordEncoder
    ) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.userPreferenceService = userPreferenceService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedRole("ROOT", "Root system user");
        seedRole("ADMIN", "Application administrator");
        seedRole("INSTRUCTOR", "Instructor user");
        seedRole("STUDENT", "Student user");
        seedUser(ROOT_EMAIL, ROOT_PASSWORD, "ROOT", "ABII", null, "Root");
        seedUser(ADMIN_EMAIL, ADMIN_PASSWORD, "ADMIN", "ABII", null, "Admin");
        seedUser(INSTRUCTOR_EMAIL, INSTRUCTOR_PASSWORD, "INSTRUCTOR", "ABII", null, "Instructor");
    }

    private void seedRole(String name, String description) {
        if (!roleRepository.existsByName(name)) {
            roleRepository.save(new Role(name, description));
        }
    }

    private void seedUser(
            String email,
            String password,
            String roleName,
            String firstName,
            String middleName,
            String lastName
    ) {
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException(roleName + " role was not seeded."));
        String encodedPassword = passwordEncoder.encode(password);
        User user = userRepository.findByEmail(email)
                .orElseGet(() -> new User(email, null, encodedPassword));

        if (user.isPasswordChangeRequired()) {
            user.completeRequiredPasswordChange(encodedPassword);
        } else {
            user.updatePasswordHash(encodedPassword);
        }
        user.markEmailVerified(LocalDateTime.now());
        if (user.getRoles().stream().noneMatch(existingRole -> roleName.equals(existingRole.getName()))) {
            user.addRole(role);
        }
        User savedUser = userRepository.save(user);

        if (!profileRepository.existsByUser(savedUser)) {
            profileRepository.save(new Profile(savedUser, firstName, middleName, lastName));
        }
        userPreferenceService.createDefaultPreferences(savedUser);
    }
}
