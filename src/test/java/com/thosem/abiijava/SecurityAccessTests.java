package com.thosem.abiijava;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.auth.Profile;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.CourseModule;
import com.thosem.abiijava.entity.course.Lesson;
import com.thosem.abiijava.entity.preference.UserPreference;
import com.thosem.abiijava.entity.security.MfaCredential;
import com.thosem.abiijava.enums.course.CourseLevel;
import com.thosem.abiijava.enums.course.CourseStatus;
import com.thosem.abiijava.enums.course.LessonType;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.repository.auth.RoleRepository;
import com.thosem.abiijava.repository.auth.ProfileRepository;
import com.thosem.abiijava.repository.course.CourseModuleRepository;
import com.thosem.abiijava.repository.course.CourseRepository;
import com.thosem.abiijava.repository.course.LessonRepository;
import com.thosem.abiijava.repository.preference.UserPreferenceRepository;
import com.thosem.abiijava.repository.security.MfaCredentialRepository;
import com.thosem.abiijava.security.MfaAuthenticationState;
import com.thosem.abiijava.service.course.CourseReviewService;
import com.thosem.abiijava.service.learning.EnrollmentService;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;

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
    @Autowired private MfaCredentialRepository mfaCredentials;
    @Autowired private EntityManager entityManager;
    @Autowired private CourseReviewService courseReviewService;
    @Autowired private EnrollmentService enrollmentService;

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
    @WithMockUser(username = "course-list-admin@example.com", authorities = {"ROLE_ADMIN", "ACCOUNT_ACTIVE"})
    void adminCanOpenCourseReviewListWithSubmittedCourses() throws Exception {
        User instructor = users.findByEmail("instructor@abii.com").orElseThrow();
        Course course = courseRepository.save(new Course(
                instructor,
                "Admin review list test",
                "admin-review-list-test",
                "Short description",
                "Description",
                BigDecimal.ZERO,
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        course.submitForReview();
        courseRepository.saveAndFlush(course);
        entityManager.clear();

        mockMvc.perform(get("/admin/courses"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Admin review list test")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("instructor@abii.com")));
    }

    @Test
    @WithMockUser(username = "admin@abii.com", authorities = {"ROLE_ADMIN", "ACCOUNT_ACTIVE"})
    void adminCanCreateCourseFromAdminArea() throws Exception {
        enableMfa(users.findByEmail("admin@abii.com").orElseThrow());

        mockMvc.perform(get("/admin/courses/create")
                        .sessionAttr(MfaAuthenticationState.VERIFIED, true))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Create course")));

        mockMvc.perform(post("/admin/courses").with(csrf())
                        .sessionAttr(MfaAuthenticationState.VERIFIED, true)
                        .param("title", "Admin Created Course")
                        .param("shortDescription", "Created by admin")
                        .param("description", "Admin course description")
                        .param("level", "BEGINNER")
                        .param("price", "0.00")
                        .param("currencyCode", "ZAR")
                        .param("outcomes", "Understand the topic")
                        .param("requirements", "An account")
                        .param("prerequisites", "None"))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern("/admin/courses/*"));

        Long adminId = users.findByEmail("admin@abii.com").orElseThrow().getId();
        Course created = courseRepository.findAll().stream()
                .filter(course -> "Admin Created Course".equals(course.getTitle()))
                .findFirst()
                .orElseThrow();
        assertEquals(adminId, created.getOwner().getId());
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
        mockMvc.perform(get("/student/courses"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("There are no courses")));
    }

    @Test
    @Transactional
    @WithMockUser(username = "student-dashboard@example.com", authorities = {"ROLE_STUDENT", "ACCOUNT_ACTIVE"})
    void studentDashboardShowsPersonalLearningData() throws Exception {
        User student = new User("student-dashboard@example.com", null, "$2a$10$test");
        student.markEmailVerified(LocalDateTime.now());
        student.addRole(roles.findByName("STUDENT").orElseThrow());
        users.save(student);

        User instructor = users.findByEmail("instructor@abii.com").orElseThrow();
        Course course = courseRepository.save(new Course(
                instructor,
                "Student dashboard course",
                "student-dashboard-course",
                "Short description",
                "Description",
                BigDecimal.ZERO,
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        course.approve(instructor);
        courseRepository.saveAndFlush(course);
        enrollmentService.enroll(student, course);

        mockMvc.perform(get("/student/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Student overview")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("My courses")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("1 paid of 1 enrolled")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("100%")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("null%"))));
    }

    @Test
    @Transactional
    @WithMockUser(username = "dashboard-instructor@example.com", authorities = {"ROLE_INSTRUCTOR", "ACCOUNT_ACTIVE"})
    void instructorDashboardShowsOwnedCourseData() throws Exception {
        User instructor = new User("dashboard-instructor@example.com", null, "$2a$10$test");
        instructor.markEmailVerified(LocalDateTime.now());
        instructor.addRole(roles.findByName("INSTRUCTOR").orElseThrow());
        users.save(instructor);

        Course course = courseRepository.save(new Course(
                instructor,
                "Instructor dashboard course",
                "instructor-dashboard-course",
                "Short description",
                "Description",
                BigDecimal.ZERO,
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        course.approve(instructor);
        courseRepository.saveAndFlush(course);

        mockMvc.perform(get("/instructor/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Instructor overview")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Total courses")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("1 published of 1 total")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("100%")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("null%"))));
    }

    @Test
    @Transactional
    @WithMockUser(username = "paid-student@example.com", authorities = {"ROLE_STUDENT", "ACCOUNT_ACTIVE"})
    void paidCourseEnrollmentShowsPaymentAndLocksPaidLessonsUntilActive() throws Exception {
        User student = new User("paid-student@example.com", null, "$2a$10$test");
        student.markEmailVerified(LocalDateTime.now());
        student.addRole(roles.findByName("STUDENT").orElseThrow());
        users.save(student);

        User instructor = users.findByEmail("instructor@abii.com").orElseThrow();
        Course course = courseRepository.save(new Course(
                instructor,
                "Paid student flow",
                "paid-student-flow",
                "Short description",
                "Description",
                new BigDecimal("250.00"),
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        CourseModule freeModule = moduleRepository.save(new CourseModule(course, "Preview module", "Module description", "Overview", true, 1));
        CourseModule paidModule = moduleRepository.save(new CourseModule(course, "Paid module", "Module description", "Overview", false, 2));
        Lesson freeLesson = lessonRepository.save(new Lesson(freeModule, "Free lesson", "Lesson description", LessonType.RICH_TEXT, 5, "<p>Free</p>", null, null, 1));
        Lesson paidLesson = lessonRepository.save(new Lesson(paidModule, "Paid lesson", "Lesson description", LessonType.RICH_TEXT, 8, "<p>Paid</p>", null, null, 1));
        course.approve(instructor);
        courseRepository.saveAndFlush(course);
        entityManager.clear();

        mockMvc.perform(post("/student/courses/{slug}/enroll", course.getSlug()).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/courses/" + course.getSlug() + "/payment"));

        mockMvc.perform(get("/student/courses/{slug}/learn", course.getSlug()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Continue payment")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Paid lesson")));

        mockMvc.perform(get("/student/courses/{slug}/learn/{lessonId}", course.getSlug(), freeLesson.getPublicId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Free lesson")));

        mockMvc.perform(get("/student/courses/{slug}/learn/{lessonId}", course.getSlug(), paidLesson.getPublicId()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/student/courses/" + course.getSlug() + "/payment"));

        mockMvc.perform(post("/student/courses/{slug}/payment", course.getSlug()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Not implemented")));
    }

    @Test
    @Transactional
    @WithMockUser(username = "instructor@abii.com", authorities = {"ROLE_INSTRUCTOR", "ACCOUNT_ACTIVE"})
    void courseOwnerCanSeeEnrolledStudents() throws Exception {
        User student = new User("roster-student@example.com", null, "$2a$10$test");
        student.markEmailVerified(LocalDateTime.now());
        student.addRole(roles.findByName("STUDENT").orElseThrow());
        users.save(student);

        User instructor = users.findByEmail("instructor@abii.com").orElseThrow();
        Course course = courseRepository.save(new Course(
                instructor,
                "Roster course",
                "roster-course",
                "Short description",
                "Description",
                BigDecimal.ZERO,
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        course.approve(instructor);
        courseRepository.saveAndFlush(course);
        enrollmentService.enroll(student, course);

        mockMvc.perform(get("/instructor/courses/{id}/students", course.getPublicId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("roster-student@example.com")));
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
    void instructorCanCreateEveryLessonType() throws Exception {
        User instructor = users.findByEmail("instructor@abii.com").orElseThrow();
        Course course = courseRepository.save(new Course(
                instructor,
                "Every lesson type test",
                "every-lesson-type-test",
                "Short description",
                "Description",
                BigDecimal.ZERO,
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        CourseModule module = moduleRepository.save(new CourseModule(
                course,
                "Every type module",
                "Module description",
                "Final overview",
                false,
                1
        ));

        mockMvc.perform(multipart("/instructor/modules/{modulePublicId}/lessons", module.getPublicId())
                        .param("title", "Rich text lesson")
                        .param("description", "Lesson description")
                        .param("lessonType", "RICH_TEXT")
                        .param("estimatedDurationMinutes", "5")
                        .param("contentText", "<p>Rich lesson body</p>")
                        .param("sortOrder", "1")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(multipart("/instructor/modules/{modulePublicId}/lessons", module.getPublicId())
                        .param("title", "YouTube lesson")
                        .param("description", "Lesson description")
                        .param("lessonType", "YOUTUBE_EMBED")
                        .param("estimatedDurationMinutes", "6")
                        .param("externalUrl", "https://youtube.com/watch?v=abc123")
                        .param("sortOrder", "2")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(multipart("/instructor/modules/{modulePublicId}/lessons", module.getPublicId())
                        .file(new MockMultipartFile("mediaFile", "lesson.mp4", "video/mp4", "video".getBytes()))
                        .param("title", "Video lesson")
                        .param("description", "Lesson description")
                        .param("lessonType", "VIDEO_UPLOAD")
                        .param("estimatedDurationMinutes", "7")
                        .param("sortOrder", "3")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(multipart("/instructor/modules/{modulePublicId}/lessons", module.getPublicId())
                        .file(new MockMultipartFile("mediaFile", "lesson.pdf", "application/pdf", "%PDF".getBytes()))
                        .param("title", "PDF lesson")
                        .param("description", "Lesson description")
                        .param("lessonType", "PDF_DOCUMENT")
                        .param("estimatedDurationMinutes", "8")
                        .param("sortOrder", "4")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(multipart("/instructor/modules/{modulePublicId}/lessons", module.getPublicId())
                        .file(new MockMultipartFile("mediaFile", "lesson.png", "image/png", new byte[] {1, 2, 3}))
                        .param("title", "Image lesson")
                        .param("description", "Lesson description")
                        .param("lessonType", "IMAGE")
                        .param("estimatedDurationMinutes", "9")
                        .param("sortOrder", "5")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection());

        entityManager.flush();
        entityManager.clear();

        var createdLessons = lessonRepository.findByModuleOrderBySortOrderAsc(module);
        assertEquals(5, createdLessons.size());
        assertEquals(List.of(
                LessonType.RICH_TEXT,
                LessonType.YOUTUBE_EMBED,
                LessonType.VIDEO_UPLOAD,
                LessonType.PDF_DOCUMENT,
                LessonType.IMAGE
        ), createdLessons.stream().map(Lesson::getLessonType).toList());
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
    @Transactional
    @WithMockUser(username = "admin@abii.com",
            authorities = {"ROLE_ADMIN", "ACCOUNT_ACTIVE"})
    void adminCannotApproveOwnCourseThroughReviewController() throws Exception {
        User admin = users.findByEmail("admin@abii.com").orElseThrow();
        enableMfa(admin);
        Course adminCourse = courseRepository.save(new Course(
                admin,
                "Admin self review web test",
                "admin-self-review-web-test",
                "Short description",
                "Description",
                BigDecimal.ZERO,
                "ZAR",
                CourseLevel.BEGINNER,
                null
        ));
        CourseModule module = moduleRepository.save(new CourseModule(adminCourse, "Admin web module", "Module description", "Overview", false, 1));
        lessonRepository.save(new Lesson(module, "Admin web lesson", "Lesson description", LessonType.RICH_TEXT, 8, "<p>Body</p>", null, null, 1));
        adminCourse.submitForReview();
        courseRepository.saveAndFlush(adminCourse);
        entityManager.clear();

        mockMvc.perform(get("/admin/courses/{id}/review", adminCourse.getPublicId())
                        .sessionAttr(MfaAuthenticationState.VERIFIED, true))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("You cannot review a course you created.")));

        mockMvc.perform(post("/admin/courses/{id}/approve", adminCourse.getPublicId()).with(csrf())
                        .sessionAttr(MfaAuthenticationState.VERIFIED, true))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/courses/" + adminCourse.getPublicId() + "/review"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash().attribute("error", "Admins cannot review their own course."));

        entityManager.flush();
        entityManager.clear();
        assertEquals(CourseStatus.PENDING_REVIEW, courseRepository.findByPublicId(adminCourse.getPublicId()).orElseThrow().getStatus());
    }

    private void enableMfa(User user) {
        MfaCredential credential = mfaCredentials.findByUser(user)
                .orElseGet(() -> new MfaCredential(user, "encrypted-test-secret"));
        credential.enable(LocalDateTime.now());
        mfaCredentials.saveAndFlush(credential);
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
