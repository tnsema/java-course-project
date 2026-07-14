package com.thosem.abiijava.controller.instructor;

import com.thosem.abiijava.dto.course.CourseRequest;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.enums.course.CourseLevel;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.course.CourseModuleService;
import com.thosem.abiijava.service.course.CourseService;
import com.thosem.abiijava.service.course.LessonService;
import com.thosem.abiijava.service.learning.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
@RequestMapping("/instructor/courses")
public class InstructorCourseController {
    private final CourseService courses;
    private final CourseModuleService modules;
    private final LessonService lessons;
    private final EnrollmentService enrollments;
    private final UserRepository users;
    public InstructorCourseController(CourseService courses, CourseModuleService modules, LessonService lessons, EnrollmentService enrollments, UserRepository users) {
        this.courses = courses; this.modules = modules; this.lessons = lessons; this.enrollments = enrollments; this.users = users;
    }
    @GetMapping("/{publicId}/students")
    public String enrolledStudents(Authentication authentication, @PathVariable UUID publicId, Model model) {
        Course course = courses.byPublicId(publicId);
        courses.requireOwner(currentUser(authentication), course);
        model.addAttribute("course", course);
        model.addAttribute("enrollments", enrollments.byCourse(course));
        return "instructor/courses/students";
    }
    @GetMapping
    public String list(Authentication authentication, Model model) {
        model.addAttribute("courses", courses.ownedCourses(currentUser(authentication)));
        return "instructor/courses/list";
    }
    @GetMapping("/create")
    public String create(Model model) {
        model.addAttribute("courseRequest", new CourseRequest());
        model.addAttribute("levels", CourseLevel.values());
        return "instructor/courses/create";
    }
    @PostMapping
    public String store(Authentication authentication, @Valid @ModelAttribute CourseRequest courseRequest, BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) { model.addAttribute("levels", CourseLevel.values()); return "instructor/courses/create"; }
        Course course = courses.create(currentUser(authentication), courseRequest);
        redirectAttributes.addFlashAttribute("success", "Course created. Add modules and lessons before review.");
        return "redirect:/instructor/courses/" + course.getPublicId();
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
        return "instructor/courses/view";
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
        return "instructor/courses/edit";
    }
    @PostMapping("/{publicId}/update")
    public String update(Authentication authentication, @PathVariable UUID publicId, @Valid @ModelAttribute CourseRequest courseRequest, BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
        Course course = courses.byPublicId(publicId);
        if (bindingResult.hasErrors()) { model.addAttribute("course", course); model.addAttribute("levels", CourseLevel.values()); return "instructor/courses/edit"; }
        courses.update(currentUser(authentication), publicId, courseRequest);
        redirectAttributes.addFlashAttribute("success", "Course updated.");
        return "redirect:/instructor/courses/" + publicId;
    }
    @PostMapping("/{publicId}/submit-review")
    public String submit(Authentication authentication, @PathVariable UUID publicId, RedirectAttributes redirectAttributes) {
        try {
            courses.submitForReview(currentUser(authentication), publicId, modules, lessons);
            redirectAttributes.addFlashAttribute("success", "Course submitted for review.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", reviewReadinessMessage(ex));
            return "redirect:/instructor/courses/" + publicId;
        }
        return "redirect:/instructor/courses";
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
