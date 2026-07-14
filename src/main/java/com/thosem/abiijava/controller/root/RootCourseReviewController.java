package com.thosem.abiijava.controller.root;

import com.thosem.abiijava.dto.course.CourseReviewRequest;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.Lesson;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.course.CourseModuleService;
import com.thosem.abiijava.service.course.CourseReviewService;
import com.thosem.abiijava.service.course.CourseService;
import com.thosem.abiijava.service.course.LessonService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
@RequestMapping("/root/courses")
public class RootCourseReviewController {
    private final CourseService courses; private final CourseReviewService review; private final CourseModuleService modules; private final LessonService lessons; private final UserRepository users;
    public RootCourseReviewController(CourseService courses, CourseReviewService review, CourseModuleService modules, LessonService lessons, UserRepository users) {
        this.courses = courses; this.review = review; this.modules = modules; this.lessons = lessons; this.users = users;
    }
    @GetMapping
    public String list(Model model) { model.addAttribute("courses", courses.reviewableCourses()); return "root/courses/list"; }
    @GetMapping("/{publicId}/review")
    public String review(@PathVariable UUID publicId, Model model) {
        Course course = courses.byPublicId(publicId);
        model.addAttribute("course", course); model.addAttribute("modules", modules.byCourse(course)); model.addAttribute("lessons", lessons.byCourse(course)); model.addAttribute("reviews", courses.reviews(course)); model.addAttribute("reviewRequest", new CourseReviewRequest());
        return "root/courses/review";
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
        model.addAttribute("previewBackUrl", "/root/courses/" + publicId + "/review");
        model.addAttribute("previewBasePath", "/root/courses/" + publicId + "/student-preview");
        return "student/courses/learn";
    }
    @PostMapping("/{publicId}/approve")
    public String approve(Authentication authentication, @PathVariable UUID publicId, RedirectAttributes redirectAttributes) {
        review.approve(currentUser(authentication), publicId); redirectAttributes.addFlashAttribute("success", "Course approved and published.");
        return "redirect:/root/courses";
    }
    @PostMapping("/{publicId}/reject")
    public String reject(Authentication authentication, @PathVariable UUID publicId, @ModelAttribute CourseReviewRequest request, RedirectAttributes redirectAttributes) {
        review.reject(currentUser(authentication), publicId, request.getReviewNotes()); redirectAttributes.addFlashAttribute("success", "Course rejected with notes.");
        return "redirect:/root/courses";
    }
    @PostMapping("/{publicId}/request-changes")
    public String requestChanges(Authentication authentication, @PathVariable UUID publicId, @ModelAttribute CourseReviewRequest request, RedirectAttributes redirectAttributes) {
        review.requestChanges(currentUser(authentication), publicId, request.getReviewNotes()); redirectAttributes.addFlashAttribute("success", "Corrections requested.");
        return "redirect:/root/courses";
    }
    private Lesson selectedPreviewLesson(Course course, java.util.List<Lesson> courseLessons, UUID lessonPublicId) {
        if (lessonPublicId == null) return courseLessons.stream().findFirst().orElse(null);
        Lesson lesson = lessons.byPublicId(lessonPublicId);
        if (!lesson.getModule().getCourse().getPublicId().equals(course.getPublicId())) throw new ResourceNotFoundException("Lesson not found.");
        return lesson;
    }
    private User currentUser(Authentication authentication) { return users.findByEmail(authentication.getName()).orElseThrow(() -> new ResourceNotFoundException("User not found.")); }
}
