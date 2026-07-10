package com.thosem.abiijava;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.auth.Profile;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.CourseModule;
import com.thosem.abiijava.entity.course.Lesson;
import com.thosem.abiijava.entity.preference.UserPreference;
import com.thosem.abiijava.enums.course.CourseLevel;
import com.thosem.abiijava.enums.course.LessonType;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.repository.auth.RoleRepository;
import com.thosem.abiijava.repository.auth.ProfileRepository;
import com.thosem.abiijava.repository.course.CourseModuleRepository;
import com.thosem.abiijava.repository.course.CourseRepository;
import com.thosem.abiijava.repository.course.LessonRepository;
import com.thosem.abiijava.repository.preference.UserPreferenceRepository;
import com.thosem.abiijava.service.course.CourseReviewService;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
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
    @Autowired private CourseRepository courseRepository;
    @Autowired private CourseModuleRepository moduleRepository;
    @Autowired private LessonRepository lessonRepository;
    @Autowired private EntityManager entityManager;
    @Autowired private CourseReviewService courseReviewService;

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
    @WithMockUser(authorities = {"ROLE_STUDENT", "ACCOUNT_ACTIVE"})
    void studentCanOpenCourseCatalog() throws Exception {
        mockMvc.perform(get("/student/courses")).andExpect(status().isOk());
    }

    @Test
    @Transactional
    @WithMockUser(username = "instructor@abii.com",
            authorities = {"ROLE_INSTRUCTOR", "ACCOUNT_ACTIVE"})
    void instructorCanOpenCourseModulesPage() throws Exception {
        User instructor = users.findByEmail("instructor@abii.com").orElseThrow();
        Course course = courseRepository.save(new Course(
                instructor,
                "Instructor module test",
                "instructor-module-test",
                "Short description",
                "Description",
                BigDecimal.ZERO,
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        moduleRepository.save(new CourseModule(
                course,
                "Getting started",
                "Module description",
                "Final overview",
                false,
                1
        ));

        mockMvc.perform(get("/instructor/courses/{id}/modules", course.getPublicId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Getting started")));
    }

    @Test
    @Transactional
    @WithMockUser(username = "instructor@abii.com",
            authorities = {"ROLE_INSTRUCTOR", "ACCOUNT_ACTIVE"})
    void instructorCanOpenModuleLessonsPage() throws Exception {
        User instructor = users.findByEmail("instructor@abii.com").orElseThrow();
        Course course = courseRepository.save(new Course(
                instructor,
                "Instructor lesson test",
                "instructor-lesson-test",
                "Short description",
                "Description",
                BigDecimal.ZERO,
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        CourseModule module = moduleRepository.save(new CourseModule(
                course,
                "Lesson module",
                "Module description",
                "Final overview",
                false,
                1
        ));
        Lesson lesson = new Lesson(
                module,
                "First lesson",
                "Lesson description",
                LessonType.RICH_TEXT,
                10,
                "<p>Hello</p>",
                null,
                null,
                1
        );
        lesson.publish();
        lessonRepository.save(lesson);

        mockMvc.perform(get("/instructor/modules/{id}/lessons", module.getPublicId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("First lesson")));
    }

    @Test
    @Transactional
    @WithMockUser(username = "instructor@abii.com",
            authorities = {"ROLE_INSTRUCTOR", "ACCOUNT_ACTIVE"})
    void instructorLessonCreatePageUsesTypeSpecificFields() throws Exception {
        User instructor = users.findByEmail("instructor@abii.com").orElseThrow();
        Course course = courseRepository.save(new Course(
                instructor,
                "Instructor lesson create test",
                "instructor-lesson-create-test",
                "Short description",
                "Description",
                BigDecimal.ZERO,
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        CourseModule module = moduleRepository.save(new CourseModule(
                course,
                "Create lesson module",
                "Module description",
                "Final overview",
                false,
                1
        ));

        mockMvc.perform(get("/instructor/modules/{id}/lessons/create", module.getPublicId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("lesson-builder")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("data-lesson-step=\"type\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("data-lesson-step=\"content\" hidden")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("data-rich-text-editor"))));

        mockMvc.perform(get("/instructor/lessons/type-fields").param("lessonType", "RICH_TEXT"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Rich text content")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("data-rich-text-editor")));

        mockMvc.perform(get("/instructor/lessons/type-fields").param("lessonType", "VIDEO_UPLOAD"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Video file")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("data-rich-text-editor"))));
    }

    @Test
    @Transactional
    @WithMockUser(username = "instructor@abii.com",
            authorities = {"ROLE_INSTRUCTOR", "ACCOUNT_ACTIVE"})
    void instructorCanOpenCourseModuleAndLessonViewEditFlow() throws Exception {
        User instructor = users.findByEmail("instructor@abii.com").orElseThrow();
        Course course = courseRepository.save(new Course(
                instructor,
                "Instructor flow test",
                "instructor-flow-test",
                "Short description",
                "Description",
                BigDecimal.ZERO,
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        CourseModule module = moduleRepository.save(new CourseModule(
                course,
                "Flow module",
                "Module description",
                "Module overview",
                false,
                1
        ));
        Lesson lesson = lessonRepository.save(new Lesson(
                module,
                "Flow lesson",
                "Lesson description",
                LessonType.RICH_TEXT,
                12,
                "<p>Lesson body</p>",
                null,
                null,
                1
        ));

        mockMvc.perform(get("/instructor/courses"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Add course")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("View")));
        mockMvc.perform(get("/instructor/courses/{id}", course.getPublicId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Modules")));
        mockMvc.perform(get("/instructor/courses/{id}/edit", course.getPublicId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Instructor flow test")));
        mockMvc.perform(get("/instructor/courses/{id}/modules/create", course.getPublicId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Add module")));
        mockMvc.perform(get("/instructor/modules/{id}", module.getPublicId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lessons")));
        mockMvc.perform(get("/instructor/modules/{id}/edit", module.getPublicId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Flow module")));
        mockMvc.perform(get("/instructor/lessons/{id}", lesson.getPublicId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Flow lesson")));
        mockMvc.perform(get("/instructor/lessons/{id}/edit", lesson.getPublicId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("data-rich-text-editor")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Flow lesson")));
    }

    @Test
    @WithMockUser(username = "instructor@abii.com",
            authorities = {"ROLE_INSTRUCTOR", "ACCOUNT_ACTIVE"})
    void instructorCanOpenLessonDetailsWithoutOpenSessionInView() throws Exception {
        User instructor = users.findByEmail("instructor@abii.com").orElseThrow();
        Course course = courseRepository.save(new Course(
                instructor,
                "Lesson detail lazy test",
                "lesson-detail-lazy-test",
                "Short description",
                "Description",
                BigDecimal.ZERO,
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        CourseModule module = moduleRepository.save(new CourseModule(
                course,
                "Lazy module",
                "Module description",
                "Module overview",
                false,
                1
        ));
        Lesson lesson = lessonRepository.save(new Lesson(
                module,
                "Lazy detail lesson",
                "Lesson description",
                LessonType.RICH_TEXT,
                12,
                "<p>Lesson body</p>",
                null,
                null,
                1
        ));

        mockMvc.perform(get("/instructor/lessons/{id}", lesson.getPublicId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lazy detail lesson")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lazy module")));
    }

    @Test
    @Transactional
    @WithMockUser(username = "instructor@abii.com",
            authorities = {"ROLE_INSTRUCTOR", "ACCOUNT_ACTIVE"})
    void submitReviewRedirectsWithFriendlyReadinessError() throws Exception {
        User instructor = users.findByEmail("instructor@abii.com").orElseThrow();
        Course course = courseRepository.save(new Course(
                instructor,
                "Review readiness test",
                "review-readiness-test",
                "Short description",
                "Description",
                BigDecimal.ZERO,
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        moduleRepository.save(new CourseModule(
                course,
                "Empty module",
                "Module description",
                "Module overview",
                false,
                1
        ));

        mockMvc.perform(post("/instructor/courses/{id}/submit-review", course.getPublicId()).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl("/instructor/courses/" + course.getPublicId()))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash().attribute("error",
                        "This course is not ready for review yet. Add at least one lesson to every module, then submit it again."));

        mockMvc.perform(get("/instructor/courses/{id}", course.getPublicId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Review readiness test")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Submit for review")));
    }

    @Test
    @Transactional
    @WithMockUser(username = "reviewer@example.com",
            authorities = {"ROLE_ADMIN", "ACCOUNT_ACTIVE"})
    void adminCourseReviewPublishesCourseAndShowsToStudents() throws Exception {
        User reviewer = new User("reviewer@example.com", null, "$2a$10$test");
        reviewer.markEmailVerified(LocalDateTime.now());
        reviewer.addRole(roles.findByName("ADMIN").orElseThrow());
        users.save(reviewer);
        User instructor = users.findByEmail("instructor@abii.com").orElseThrow();
        Course course = courseRepository.save(new Course(
                instructor,
                "Publish review test",
                "publish-review-test",
                "Short description",
                "Description",
                BigDecimal.ZERO,
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        CourseModule module = moduleRepository.save(new CourseModule(course, "Publish module", "Module description", "Overview", false, 1));
        lessonRepository.save(new Lesson(module, "Publish lesson", "Lesson description", LessonType.RICH_TEXT, 8, "<p>Body</p>", null, null, 1));
        course.submitForReview();
        courseRepository.save(course);

        courseReviewService.approve(reviewer, course.getPublicId());
        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(get("/student/courses")
                        .with(user("student-review-viewer@example.com").authorities(
                                new SimpleGrantedAuthority("ROLE_STUDENT"),
                                new SimpleGrantedAuthority("ACCOUNT_ACTIVE"))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Publish review test")));
    }

    @Test
    @Transactional
    @WithMockUser(username = "correction-reviewer@example.com",
            authorities = {"ROLE_ADMIN", "ACCOUNT_ACTIVE"})
    void correctionsAreStoredForInstructorAndAdminCannotReviewOwnCourse() throws Exception {
        User reviewer = new User("correction-reviewer@example.com", null, "$2a$10$test");
        reviewer.markEmailVerified(LocalDateTime.now());
        reviewer.addRole(roles.findByName("ADMIN").orElseThrow());
        users.save(reviewer);
        User instructor = users.findByEmail("instructor@abii.com").orElseThrow();
        Course course = courseRepository.save(new Course(
                instructor,
                "Correction review test",
                "correction-review-test",
                "Short description",
                "Description",
                BigDecimal.ZERO,
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        CourseModule module = moduleRepository.save(new CourseModule(course, "Correction module", "Module description", "Overview", false, 1));
        lessonRepository.save(new Lesson(module, "Correction lesson", "Lesson description", LessonType.RICH_TEXT, 8, "<p>Body</p>", null, null, 1));
        course.submitForReview();
        courseRepository.save(course);

        courseReviewService.requestChanges(reviewer, course.getPublicId(), "Split long lessons into shorter focused lessons.");
        entityManager.flush();
        entityManager.clear();
        mockMvc.perform(get("/instructor/courses/{id}", course.getPublicId())
                        .with(user("instructor@abii.com").authorities(
                                new SimpleGrantedAuthority("ROLE_INSTRUCTOR"),
                                new SimpleGrantedAuthority("ACCOUNT_ACTIVE"))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("CHANGES_REQUESTED")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Split long lessons")));

        User admin = users.findByEmail("admin@abii.com").orElseThrow();
        Course adminCourse = courseRepository.save(new Course(
                admin,
                "Admin owned review test",
                "admin-owned-review-test",
                "Short description",
                "Description",
                BigDecimal.ZERO,
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        CourseModule adminModule = moduleRepository.save(new CourseModule(adminCourse, "Admin module", "Module description", "Overview", false, 1));
        lessonRepository.save(new Lesson(adminModule, "Admin lesson", "Lesson description", LessonType.RICH_TEXT, 8, "<p>Body</p>", null, null, 1));
        adminCourse.submitForReview();
        courseRepository.save(adminCourse);

        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> courseReviewService.approve(admin, adminCourse.getPublicId()));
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
    @WithMockUser(authorities = {"ROLE_ROOT", "ACCOUNT_ACTIVE"})
    void rootCanListInstructorApplicationsOnRootUrl() throws Exception {
        mockMvc.perform(get("/root/instructor-applications")).andExpect(status().isOk());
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
