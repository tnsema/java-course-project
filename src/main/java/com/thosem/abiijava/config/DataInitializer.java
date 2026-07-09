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
        seedRootUser();
    }

    private void seedRole(String name, String description) {
        if (!roleRepository.existsByName(name)) {
            roleRepository.save(new Role(name, description));
        }
    }

    private void seedRootUser() {
        Role rootRole = roleRepository.findByName("ROOT")
                .orElseThrow(() -> new IllegalStateException("ROOT role was not seeded."));
        User root = userRepository.findByEmail(ROOT_EMAIL)
                .orElseGet(() -> new User(ROOT_EMAIL, null, passwordEncoder.encode(ROOT_PASSWORD)));

        root.updatePasswordHash(passwordEncoder.encode(ROOT_PASSWORD));
        root.markEmailVerified(LocalDateTime.now());
        if (root.getRoles().stream().noneMatch(role -> "ROOT".equals(role.getName()))) {
            root.addRole(rootRole);
        }
        User savedRoot = userRepository.save(root);

        if (!profileRepository.existsByUser(savedRoot)) {
            profileRepository.save(new Profile(savedRoot, "ABII", null, "Root"));
        }
        userPreferenceService.createDefaultPreferences(savedRoot);
    }
}
