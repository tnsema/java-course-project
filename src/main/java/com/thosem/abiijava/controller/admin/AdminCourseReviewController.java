package com.thosem.abiijava.controller.admin;

import com.thosem.abiijava.dto.course.CourseRequest;
import com.thosem.abiijava.dto.course.CourseReviewRequest;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.Lesson;
import com.thosem.abiijava.enums.course.CourseLevel;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.InvalidCourseStateException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.course.CourseModuleService;
import com.thosem.abiijava.service.course.CourseReviewService;
import com.thosem.abiijava.service.course.CourseService;
import com.thosem.abiijava.service.course.LessonService;
import com.thosem.abiijava.service.learning.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
@RequestMapping("/admin/courses")
public class AdminCourseReviewController {
    private final CourseService courses; private final CourseReviewService review; private final CourseModuleService modules; private final LessonService lessons; private final EnrollmentService enrollments; private final UserRepository users;
    public AdminCourseReviewController(CourseService courses, CourseReviewService review, CourseModuleService modules, LessonService lessons, EnrollmentService enrollments, UserRepository users) {
        this.courses = courses; this.review = review; this.modules = modules; this.lessons = lessons; this.enrollments = enrollments; this.users = users;
    }
    @GetMapping
    public String list(Model model) { model.addAttribute("courses", courses.reviewableCourses()); return "admin/courses/list"; }
    @GetMapping("/mine")
    public String mine(Authentication authentication, Model model) {
        model.addAttribute("courses", courses.ownedCourses(currentUser(authentication)));
        return "admin/courses/mine";
    }
    @GetMapping("/create")
    public String create(Model model) {
        model.addAttribute("courseRequest", new CourseRequest());
        model.addAttribute("levels", CourseLevel.values());
        return "admin/courses/create";
    }
    @PostMapping
    public String store(Authentication authentication, @Valid @ModelAttribute CourseRequest courseRequest, BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) { model.addAttribute("levels", CourseLevel.values()); return "admin/courses/create"; }
        Course course = courses.create(currentUser(authentication), courseRequest);
        redirectAttributes.addFlashAttribute("success", "Course created. Add modules and lessons before review.");
        return "redirect:/admin/courses/" + course.getPublicId();
    }
    @GetMapping("/{publicId}")
    public String view(Authentication authentication, @PathVariable UUID publicId, Model model) {
        Course course = courses.byPublicId(publicId);
        courses.requireOwner(currentUser(authentication), course);
        model.addAttribute("course", course);
        model.addAttribute("modules", modules.byCourse(course));
        model.addAttribute("lessonCount", lessons.countByCourse(course));
        model.addAttribute("outcomes", courses.outcomes(course));
        model.addAttribute("requirements", courses.requirements(course));
        model.addAttribute("prerequisites", courses.prerequisites(course));
        model.addAttribute("reviews", courses.reviews(course));
        return "admin/courses/view";
    }
    @GetMapping("/{publicId}/edit")
    public String edit(Authentication authentication, @PathVariable UUID publicId, Model model) {
        Course course = courses.byPublicId(publicId);
        courses.requireOwner(currentUser(authentication), course);
        model.addAttribute("course", course);
        model.addAttribute("courseRequest", courses.toRequest(course));
        model.addAttribute("levels", CourseLevel.values());
        model.addAttribute("outcomes", courses.outcomes(course));
        model.addAttribute("requirements", courses.requirements(course));
        model.addAttribute("prerequisites", courses.prerequisites(course));
        return "admin/courses/edit";
    }
    @PostMapping("/{publicId}/update")
    public String update(Authentication authentication, @PathVariable UUID publicId, @Valid @ModelAttribute CourseRequest courseRequest, BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
        Course course = courses.byPublicId(publicId);
        courses.requireOwner(currentUser(authentication), course);
        if (bindingResult.hasErrors()) { model.addAttribute("course", course); model.addAttribute("levels", CourseLevel.values()); return "admin/courses/edit"; }
        courses.update(currentUser(authentication), publicId, courseRequest);
        redirectAttributes.addFlashAttribute("success", "Course updated.");
        return "redirect:/admin/courses/" + publicId;
    }
    @GetMapping("/{publicId}/students")
    public String enrolledStudents(Authentication authentication, @PathVariable UUID publicId, Model model) {
        Course course = courses.byPublicId(publicId);
        courses.requireOwner(currentUser(authentication), course);
        model.addAttribute("course", course);
        model.addAttribute("enrollments", enrollments.byCourse(course));
        return "admin/courses/students";
    }
    @PostMapping("/{publicId}/submit-review")
    public String submit(Authentication authentication, @PathVariable UUID publicId, RedirectAttributes redirectAttributes) {
        try {
            courses.submitForReview(currentUser(authentication), publicId, modules, lessons);
            redirectAttributes.addFlashAttribute("success", "Course submitted for review. Another admin or root user must review it.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", reviewReadinessMessage(ex));
            return "redirect:/admin/courses/" + publicId;
        } catch (InvalidCourseStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/admin/courses/" + publicId;
        }
        return "redirect:/admin/courses/mine";
    }
    @GetMapping("/{publicId}/review")
    public String review(Authentication authentication, @PathVariable UUID publicId, Model model) {
        Course course = courses.byPublicId(publicId);
        User reviewer = currentUser(authentication);
        model.addAttribute("course", course); model.addAttribute("modules", modules.byCourse(course)); model.addAttribute("lessons", lessons.byCourse(course)); model.addAttribute("reviews", courses.reviews(course)); model.addAttribute("reviewRequest", new CourseReviewRequest());
        model.addAttribute("canReview", canReview(reviewer, course));
        return "admin/courses/review";
    }
    @GetMapping("/{publicId}/student-preview")
    public String studentPreview(@PathVariable UUID publicId, Model model) {
        return studentPreview(publicId, null, model);
    }
    @GetMapping("/{publicId}/student-preview/{lessonPublicId}")
    public String studentPreview(@PathVariable UUID publicId, @PathVariable UUID lessonPublicId, Model model) {
        Course course = courses.byPublicId(publicId);
        var courseLessons = lessons.byCourse(course);
        Lesson selectedLesson = selectedPreviewLesson(course, courseLessons, lessonPublicId);
        model.addAttribute("course", course);
        model.addAttribute("modules", modules.byCourse(course));
        model.addAttribute("lessons", courseLessons);
        model.addAttribute("selectedLesson", selectedLesson);
        model.addAttribute("hasEnrollment", true);
        model.addAttribute("hasActiveEnrollment", true);
        model.addAttribute("enrollment", null);
        model.addAttribute("reviewerPreview", true);
        model.addAttribute("previewBackUrl", "/admin/courses/" + publicId + "/review");
        model.addAttribute("previewBasePath", "/admin/courses/" + publicId + "/student-preview");
        return "student/courses/learn";
    }
    @PostMapping("/{publicId}/approve")
    public String approve(Authentication authentication, @PathVariable UUID publicId, RedirectAttributes redirectAttributes) {
        return reviewAction(publicId, redirectAttributes, () -> {
            review.approve(currentUser(authentication), publicId); redirectAttributes.addFlashAttribute("success", "Course approved and published.");
        });
    }
    @PostMapping("/{publicId}/reject")
    public String reject(Authentication authentication, @PathVariable UUID publicId, @ModelAttribute CourseReviewRequest request, RedirectAttributes redirectAttributes) {
        return reviewAction(publicId, redirectAttributes, () -> {
            review.reject(currentUser(authentication), publicId, request.getReviewNotes()); redirectAttributes.addFlashAttribute("success", "Course rejected with notes.");
        });
    }
    @PostMapping("/{publicId}/request-changes")
    public String requestChanges(Authentication authentication, @PathVariable UUID publicId, @ModelAttribute CourseReviewRequest request, RedirectAttributes redirectAttributes) {
        return reviewAction(publicId, redirectAttributes, () -> {
            review.requestChanges(currentUser(authentication), publicId, request.getReviewNotes()); redirectAttributes.addFlashAttribute("success", "Corrections requested.");
        });
    }
    private String reviewAction(UUID publicId, RedirectAttributes redirectAttributes, Runnable action) {
        try {
            action.run();
            return "redirect:/admin/courses";
        } catch (AccessDeniedException | BadRequestException | InvalidCourseStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/admin/courses/" + publicId + "/review";
        }
    }
    private boolean canReview(User reviewer, Course course) {
        boolean root = courses.hasRole(reviewer, "ROOT");
        boolean admin = courses.hasRole(reviewer, "ADMIN");
        return (root || admin) && (root || !course.getOwner().getId().equals(reviewer.getId()));
    }
    private Lesson selectedPreviewLesson(Course course, java.util.List<Lesson> courseLessons, UUID lessonPublicId) {
        if (lessonPublicId == null) return courseLessons.stream().findFirst().orElse(null);
        Lesson lesson = lessons.byPublicId(lessonPublicId);
        if (!lesson.getModule().getCourse().getPublicId().equals(course.getPublicId())) throw new ResourceNotFoundException("Lesson not found.");
        return lesson;
    }
    private String reviewReadinessMessage(BadRequestException ex) {
        if (ex.getMessage() != null && ex.getMessage().contains("Every module")) {
            return "This course is not ready for review yet. Add at least one lesson to every module, then submit it again.";
        }
        if (ex.getMessage() != null && ex.getMessage().contains("at least one module")) {
            return "This course is not ready for review yet. Add at least one module first, then add lessons before submitting.";
        }
        return ex.getMessage();
    }
    private User currentUser(Authentication authentication) { return users.findByEmail(authentication.getName()).orElseThrow(() -> new ResourceNotFoundException("User not found.")); }
}
