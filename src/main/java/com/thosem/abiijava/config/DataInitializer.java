package com.thosem.abiijava.config;

import com.thosem.abiijava.entity.auth.Role;
import com.thosem.abiijava.repository.auth.RoleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;

    public DataInitializer(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        seedRole("ROOT", "Root system user");
        seedRole("ADMIN", "Application administrator");
        seedRole("INSTRUCTOR", "Instructor user");
        seedRole("STUDENT", "Student user");
    }

    private void seedRole(String name, String description) {
        if (!roleRepository.existsByName(name)) {
            roleRepository.save(new Role(name, description));
        }
    }
}
