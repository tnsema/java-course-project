package com.thosem.abiijava.security;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.repository.auth.UserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public DatabaseUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String normalizedEmail = email.trim().toLowerCase(java.util.Locale.ROOT);
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid email or password."));
        user.unlockIfExpired(LocalDateTime.now());
        userRepository.save(user);

        var authorities = new ArrayList<>(user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName()))
                .toList());
        if (user.getAccountStatus() == com.thosem.abiijava.enums.AccountStatus.ACTIVE
                && !user.isPasswordChangeRequired()) {
            authorities.add(new SimpleGrantedAuthority("ACCOUNT_ACTIVE"));
        }
        if (user.isPasswordChangeRequired()) {
            authorities.add(new SimpleGrantedAuthority("PASSWORD_CHANGE_REQUIRED"));
        }

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(user.getPasswordHash() == null ? "{noop}ACCOUNT_SETUP_REQUIRED" : user.getPasswordHash())
                .authorities(authorities)
                .accountExpired(false)
                .accountLocked(user.getAccountStatus() == com.thosem.abiijava.enums.AccountStatus.LOCKED)
                .credentialsExpired(user.isTemporaryPasswordExpired(LocalDateTime.now()))
                .disabled(user.getAccountStatus() == com.thosem.abiijava.enums.AccountStatus.SUSPENDED)
                .build();
    }
}
