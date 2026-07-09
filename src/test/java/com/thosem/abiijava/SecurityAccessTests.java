package com.thosem.abiijava;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.auth.Profile;
import com.thosem.abiijava.entity.preference.UserPreference;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.repository.auth.RoleRepository;
import com.thosem.abiijava.repository.auth.ProfileRepository;
import com.thosem.abiijava.repository.preference.UserPreferenceRepository;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityAccessTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired private UserRepository users;
    @Autowired private RoleRepository roles;
    @Autowired private ProfileRepository profiles;
    @Autowired private UserPreferenceRepository preferences;

    @Test
    void anonymousUserCannotOpenProtectedPages() throws Exception {
        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void mfaChallengeIsPublicButCsrfProtected() throws Exception {
        mockMvc.perform(get("/mfa/challenge")).andExpect(status().is3xxRedirection());
        mockMvc.perform(post("/mfa/challenge")).andExpect(status().isForbidden());
    }

    @Test
    @Transactional
    @WithMockUser(username = "settings@example.com",
            authorities = {"ROLE_STUDENT", "ACCOUNT_ACTIVE"})
    void responsiveSettingsAndMfaControlsRenderForAuthenticatedUser() throws Exception {
        User user = new User("settings@example.com", null, "$2a$10$test");
        user.markEmailVerified(LocalDateTime.now());
        user.addRole(roles.findByName("STUDENT").orElseThrow());
        users.save(user);
        profiles.save(new Profile(user, "Mobile", null, "Student"));
        preferences.save(new UserPreference(user));

        mockMvc.perform(get("/settings").param("tab", "security"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Sign-in and security")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Set up authenticator")));
    }

    @Test
    @WithMockUser(authorities = {"ROLE_STUDENT", "ACCOUNT_ACTIVE"})
    void studentCannotOpenAdminOrRootPages() throws Exception {
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isForbidden());
        mockMvc.perform(get("/root/dashboard")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ROOT", "ACCOUNT_ACTIVE"})
    void rootCanOpenAdminAndRootPages() throws Exception {
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isOk());
        mockMvc.perform(get("/root/dashboard")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void pendingUserCanOnlyReachVerificationArea() throws Exception {
        mockMvc.perform(get("/verify/email")).andExpect(status().isOk());
        mockMvc.perform(get("/notifications")).andExpect(status().isForbidden());
    }

    @Test
    void csrfProtectsRegistration() throws Exception {
        mockMvc.perform(post("/register")).andExpect(status().isForbidden());
        mockMvc.perform(post("/register").with(csrf())).andExpect(status().isOk());
    }

    @Test
    void registrationDoesNotAskForPhoneAndShowsFieldErrors() throws Exception {
        mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("name=\"phone\""))));

        mockMvc.perform(post("/register").with(csrf())
                        .param("firstName", "Test")
                        .param("lastName", "Student")
                        .param("email", "student@example.com")
                        .param("password", "Cedar-River-Quartz-9842")
                        .param("confirmPassword", "Something-Entirely-Different-42"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registerRequest", "confirmPassword"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Passwords do not match.")));
    }

    @Test
    void instructorApplicationFormIsPublicAndCsrfProtected() throws Exception {
        mockMvc.perform(get("/become-instructor")).andExpect(status().isOk());
        mockMvc.perform(post("/become-instructor")).andExpect(status().isForbidden());
        mockMvc.perform(post("/become-instructor").with(csrf())).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_STUDENT", "ACCOUNT_ACTIVE"})
    void studentCannotReviewInstructorApplications() throws Exception {
        mockMvc.perform(get("/admin/instructor-applications")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_INSTRUCTOR", "ACCOUNT_ACTIVE"})
    void instructorCannotReviewInstructorApplications() throws Exception {
        mockMvc.perform(get("/admin/instructor-applications")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "ACCOUNT_ACTIVE"})
    void adminCanListInstructorApplications() throws Exception {
        mockMvc.perform(get("/admin/instructor-applications")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "ACCOUNT_ACTIVE"})
    void adminCannotCreateAnotherAdmin() throws Exception {
        mockMvc.perform(get("/root/admins/create")).andExpect(status().isForbidden());
        mockMvc.perform(post("/root/admins").with(csrf())).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ROOT", "ACCOUNT_ACTIVE"})
    void rootCanOpenAdminCreationPageAndItIsCsrfProtected() throws Exception {
        mockMvc.perform(get("/root/admins/create")).andExpect(status().isOk());
        mockMvc.perform(post("/root/admins")).andExpect(status().isForbidden());
        mockMvc.perform(post("/root/admins").with(csrf())).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_ADMIN", "PASSWORD_CHANGE_REQUIRED"})
    void temporaryAdminIsRestrictedToInitialPasswordChange() throws Exception {
        mockMvc.perform(get("/password/initial-change")).andExpect(status().isOk());
        mockMvc.perform(get("/admin/dashboard")).andExpect(status().isForbidden());
        mockMvc.perform(get("/notifications")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(authorities = {"ROLE_STUDENT", "ACCOUNT_ACTIVE"})
    void missingPageUsesBranded404Page() throws Exception {
        mockMvc.perform(get("/this-page-does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Page not found")));
    }
}
