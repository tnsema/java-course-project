package com.thosem.abiijava.controller.student;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.Lesson;
import com.thosem.abiijava.enums.course.CourseStatus;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.course.CourseModuleService;
import com.thosem.abiijava.service.course.CourseService;
import com.thosem.abiijava.service.course.LessonService;
import com.thosem.abiijava.service.learning.EnrollmentService;
import com.thosem.abiijava.service.learning.LessonProgressService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
public class StudentCourseController {
    private final CourseService courses; private final CourseModuleService modules; private final LessonService lessons;
    private final EnrollmentService enrollments; private final LessonProgressService lessonProgress; private final UserRepository users;
    public StudentCourseController(CourseService courses, CourseModuleService modules, LessonService lessons, EnrollmentService enrollments, LessonProgressService lessonProgress, UserRepository users) {
        this.courses = courses; this.modules = modules; this.lessons = lessons; this.enrollments = enrollments; this.lessonProgress = lessonProgress; this.users = users;
    }
    @GetMapping("/student/courses")
    public String list(Model model) { model.addAttribute("courses", courses.publishedCourses()); return "student/courses/list"; }
    @PostMapping("/student/courses/{slug}/enroll")
    public String enroll(Authentication authentication, @PathVariable String slug, RedirectAttributes redirectAttributes) {
        Course course = published(slug); enrollments.enroll(currentUser(authentication), course);
        redirectAttributes.addFlashAttribute("success", course.getPrice().signum() == 0 ? "You are enrolled." : "Enrollment created. Payment activation will be added next.");
        return "redirect:/student/courses/" + slug + "/learn";
    }
    @GetMapping("/student/courses/{slug}/learn")
    public String learn(Authentication authentication, @PathVariable String slug, Model model) {
        Course course = published(slug);
        model.addAttribute("course", course); model.addAttribute("modules", modules.byCourse(course)); model.addAttribute("lessons", lessons.byCourse(course));
        model.addAttribute("hasEnrollment", enrollments.hasActiveEnrollment(currentUser(authentication), course));
        return "student/courses/learn";
    }
    @GetMapping("/student/lessons/{publicId}")
    public String lesson(Authentication authentication, @PathVariable UUID publicId, Model model) {
        Lesson lesson = lessons.byPublicId(publicId);
        requireLessonAccess(currentUser(authentication), lesson);
        model.addAttribute("lesson", lesson);
        return "student/lessons/view";
    }
    @PostMapping("/student/lessons/{publicId}/complete")
    public String complete(Authentication authentication, @PathVariable UUID publicId, RedirectAttributes redirectAttributes) {
        Lesson lesson = lessons.byPublicId(publicId);
        User student = currentUser(authentication);
        requireLessonAccess(student, lesson);
        lessonProgress.complete(student, lesson);
        redirectAttributes.addFlashAttribute("success", "Lesson marked complete.");
        return "redirect:/student/courses/" + lesson.getModule().getCourse().getSlug() + "/learn";
    }
    private Course published(String slug) { Course course = courses.bySlug(slug); if (course.getStatus() != CourseStatus.PUBLISHED) throw new ResourceNotFoundException("Course not found."); return course; }
    private void requireLessonAccess(User student, Lesson lesson) {
        Course course = lesson.getModule().getCourse();
        if (lesson.getModule().isFreePreview()) return;
        if (!enrollments.hasActiveEnrollment(student, course)) throw new AccessDeniedException("Active enrollment is required for this lesson.");
    }
    private User currentUser(Authentication authentication) { return users.findByEmail(authentication.getName()).orElseThrow(() -> new ResourceNotFoundException("User not found.")); }
}
