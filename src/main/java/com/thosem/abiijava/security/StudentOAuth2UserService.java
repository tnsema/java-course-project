package com.thosem.abiijava.security;

import com.thosem.abiijava.entity.auth.Profile;
import com.thosem.abiijava.entity.auth.Role;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.enums.AccountStatus;
import com.thosem.abiijava.repository.auth.ProfileRepository;
import com.thosem.abiijava.repository.auth.RoleRepository;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.preference.UserPreferenceService;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Service
public class StudentOAuth2UserService implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private static final String STUDENT_ROLE = "STUDENT";
    private final DefaultOAuth2UserService delegate = new DefaultOAuth2UserService();
    private final UserRepository users;
    private final RoleRepository roles;
    private final ProfileRepository profiles;
    private final UserPreferenceService preferences;

    public StudentOAuth2UserService(UserRepository users, RoleRepository roles, ProfileRepository profiles, UserPreferenceService preferences) {
        this.users = users;
        this.roles = roles;
        this.profiles = profiles;
        this.preferences = preferences;
    }

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauthUser = delegate.loadUser(userRequest);
        Map<String, Object> attributes = new LinkedHashMap<>(oauthUser.getAttributes());
        String email = normalizedEmail(attributes);
        if (email == null) {
            throw oauthError("oauth2_email_missing", "OAuth2 provider did not return an email address.");
        }
        if (Boolean.FALSE.equals(attributes.get("email_verified"))) {
            throw oauthError("oauth2_email_unverified", "OAuth2 email address is not verified.");
        }

        User user = users.findByEmail(email).orElseGet(() -> createStudent(email, attributes));
        ensureStudentOnly(user);
        user.unlockIfExpired(LocalDateTime.now());
        if (user.getAccountStatus() == AccountStatus.LOCKED || user.getAccountStatus() == AccountStatus.SUSPENDED) {
            throw new DisabledException("This account cannot sign in with OAuth2.");
        }
        if (user.getEmailVerifiedAt() == null || user.getAccountStatus() == AccountStatus.PENDING_VERIFICATION) {
            user.markEmailVerified(LocalDateTime.now());
        }
        user = users.save(user);

        attributes.put("email", user.getEmail());
        var authorities = new ArrayList<>(user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName()))
                .toList());
        authorities.add(new SimpleGrantedAuthority("ACCOUNT_ACTIVE"));

        return new DefaultOAuth2User(authorities, attributes, "email");
    }

    private User createStudent(String email, Map<String, Object> attributes) {
        Role studentRole = roles.findByName(STUDENT_ROLE)
                .orElseThrow(() -> oauthError("oauth2_student_role_missing", "Default STUDENT role is missing."));
        User user = new User(email, null, null);
        user.addRole(studentRole);
        user.markEmailVerified(LocalDateTime.now());
        User saved = users.save(user);
        if (!profiles.existsByUser(saved)) {
            profiles.save(new Profile(saved, firstName(attributes), null, lastName(attributes)));
        }
        preferences.createDefaultPreferences(saved);
        return saved;
    }

    private void ensureStudentOnly(User user) {
        boolean hasStudentRole = user.getRoles().stream().anyMatch(role -> STUDENT_ROLE.equals(role.getName()));
        boolean hasNonStudentRole = user.getRoles().stream().anyMatch(role -> !STUDENT_ROLE.equals(role.getName()));
        if (!hasStudentRole || hasNonStudentRole) {
            throw oauthError("oauth2_student_only", "OAuth2 login is available only for student accounts.");
        }
    }

    private String normalizedEmail(Map<String, Object> attributes) {
        Object value = attributes.get("email");
        if (value == null || value.toString().isBlank()) return null;
        return value.toString().trim().toLowerCase(Locale.ROOT);
    }

    private String firstName(Map<String, Object> attributes) {
        String givenName = stringAttribute(attributes, "given_name");
        if (givenName != null) return givenName;
        String name = stringAttribute(attributes, "name");
        if (name == null || name.isBlank()) return "Student";
        String[] parts = name.trim().split("\\s+", 2);
        return parts[0];
    }

    private String lastName(Map<String, Object> attributes) {
        String familyName = stringAttribute(attributes, "family_name");
        if (familyName != null) return familyName;
        String name = stringAttribute(attributes, "name");
        if (name == null || name.isBlank()) return "Account";
        String[] parts = name.trim().split("\\s+", 2);
        return parts.length > 1 ? parts[1] : "Account";
    }

    private String stringAttribute(Map<String, Object> attributes, String key) {
        Object value = attributes.get(key);
        return value == null || value.toString().isBlank() ? null : value.toString().trim();
    }

    private OAuth2AuthenticationException oauthError(String code, String description) {
        return new OAuth2AuthenticationException(new OAuth2Error(code, description, null));
    }
}
