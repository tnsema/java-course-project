package com.thosem.abiijava.controller.student;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.Lesson;
import com.thosem.abiijava.entity.learning.Enrollment;
import com.thosem.abiijava.config.PaymentProperties;
import com.thosem.abiijava.enums.course.CourseStatus;
import com.thosem.abiijava.enums.learning.EnrollmentStatus;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.PaymentException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.course.CourseModuleService;
import com.thosem.abiijava.service.course.CourseService;
import com.thosem.abiijava.service.course.LessonService;
import com.thosem.abiijava.service.learning.EnrollmentService;
import com.thosem.abiijava.service.learning.LessonProgressService;
import com.thosem.abiijava.service.payment.ManualPaymentService;
import com.thosem.abiijava.service.payment.PaymentService;
import com.thosem.abiijava.service.payment.PaymentStartResult;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.UUID;

@Controller
public class StudentCourseController {
    private final CourseService courses; private final CourseModuleService modules; private final LessonService lessons;
    private final EnrollmentService enrollments; private final LessonProgressService lessonProgress; private final UserRepository users;
    private final PaymentService payments; private final ManualPaymentService manualPayments; private final PaymentProperties paymentProperties;
    public StudentCourseController(CourseService courses, CourseModuleService modules, LessonService lessons, EnrollmentService enrollments, LessonProgressService lessonProgress, UserRepository users, PaymentService payments, ManualPaymentService manualPayments, PaymentProperties paymentProperties) {
        this.courses = courses; this.modules = modules; this.lessons = lessons; this.enrollments = enrollments; this.lessonProgress = lessonProgress; this.users = users; this.payments = payments; this.manualPayments = manualPayments; this.paymentProperties = paymentProperties;
    }
    @GetMapping("/student/courses")
    public String list(Model model) { model.addAttribute("courses", courses.publishedCourses()); return "student/courses/list"; }
    @GetMapping("/student/my-courses")
    public String myCourses(Authentication authentication, Model model) {
        model.addAttribute("enrollments", enrollments.byStudent(currentUser(authentication)));
        return "student/courses/my-courses";
    }
    @PostMapping("/student/courses/{slug}/enroll")
    public String enroll(Authentication authentication, @PathVariable String slug, RedirectAttributes redirectAttributes) {
        Course course = published(slug);
        Enrollment enrollment = enrollments.enroll(currentUser(authentication), course);
        if (enrollment.getStatus() == EnrollmentStatus.PENDING_PAYMENT) {
            return "redirect:/student/courses/" + slug + "/payment";
        }
        redirectAttributes.addFlashAttribute("success", "You are enrolled.");
        return "redirect:/student/courses/" + slug + "/learn";
    }
    @GetMapping("/student/courses/{slug}/learn")
    public String learn(Authentication authentication, @PathVariable String slug, Model model) {
        return learn(authentication, slug, null, model);
    }
    @GetMapping("/student/courses/{slug}/learn/{lessonPublicId}")
    public String learn(Authentication authentication, @PathVariable String slug, @PathVariable UUID lessonPublicId, Model model) {
        User student = currentUser(authentication);
        Course course = published(slug);
        boolean hasEnrollment = enrollments.hasEnrollment(student, course);
        boolean hasActiveEnrollment = enrollments.hasActiveEnrollment(student, course);
        var courseModules = modules.byCourse(course);
        var courseLessons = lessons.byCourse(course);
        Lesson selectedLesson = null;
        if (lessonPublicId != null) {
            selectedLesson = lessons.byPublicId(lessonPublicId);
            if (!selectedLesson.getModule().getCourse().getPublicId().equals(course.getPublicId())) throw new ResourceNotFoundException("Lesson not found.");
            if (!canAccess(selectedLesson, hasActiveEnrollment)) return "redirect:/student/courses/" + slug + "/payment";
        } else {
            selectedLesson = courseLessons.stream().filter(lesson -> canAccess(lesson, hasActiveEnrollment)).findFirst().orElse(null);
        }
        model.addAttribute("course", course); model.addAttribute("modules", courseModules); model.addAttribute("lessons", courseLessons);
        model.addAttribute("selectedLesson", selectedLesson);
        model.addAttribute("hasEnrollment", hasEnrollment);
        model.addAttribute("hasActiveEnrollment", hasActiveEnrollment);
        model.addAttribute("enrollment", enrollments.find(student, course).orElse(null));
        return "student/courses/learn";
    }
    @GetMapping("/student/courses/{slug}/payment")
    public String payment(Authentication authentication, @PathVariable String slug, Model model) {
        User student = currentUser(authentication);
        Course course = published(slug);
        Enrollment enrollment = enrollments.enroll(student, course);
        if (enrollment.getStatus() == EnrollmentStatus.ACTIVE) return "redirect:/student/courses/" + slug + "/learn";
        model.addAttribute("course", course);
        model.addAttribute("student", student);
        model.addAttribute("enrollment", enrollment);
        model.addAttribute("invoice", payments.pendingInvoice(student, course));
        model.addAttribute("payments", payments.coursePayments(student, course));
        model.addAttribute("manualPayment", paymentProperties.getManual());
        model.addAttribute("paypalEnabled", paymentProperties.getPaypal().isEnabled());
        return "student/courses/payment";
    }
    @PostMapping("/student/courses/{slug}/payment/manual")
    public String manualPayment(Authentication authentication, @PathVariable String slug, @RequestParam("proof") MultipartFile proof, RedirectAttributes redirectAttributes) {
        User student = currentUser(authentication);
        Course course = published(slug);
        try {
            manualPayments.submitProof(student, course, proof);
            redirectAttributes.addFlashAttribute("success", "Proof uploaded. An admin will verify your payment.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/student/courses/" + slug + "/payment";
    }
    @PostMapping("/student/courses/{slug}/payment/paypal")
    public String paypalPayment(Authentication authentication, @PathVariable String slug, RedirectAttributes redirectAttributes) {
        User student = currentUser(authentication);
        Course course = published(slug);
        try {
            PaymentStartResult result = payments.startPaypal(student, course, absolute("/student/courses/" + slug + "/payment/paypal/return"), absolute("/student/courses/" + slug + "/payment/paypal/cancel"));
            return "redirect:" + result.redirectUrl();
        } catch (PaymentException | BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/student/courses/" + slug + "/payment";
        }
    }
    @GetMapping("/student/courses/{slug}/payment/paypal/return")
    public String paypalReturn(Authentication authentication, @PathVariable String slug, @RequestParam(required = false) String token, @RequestParam(required = false) String PayerID, RedirectAttributes redirectAttributes) {
        try {
            payments.capturePaypal(currentUser(authentication), token);
            redirectAttributes.addFlashAttribute("success", "Payment received. Your course is unlocked.");
            return "redirect:/student/courses/" + slug + "/learn";
        } catch (PaymentException | BadRequestException | ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/student/courses/" + slug + "/payment";
        }
    }
    @GetMapping("/student/courses/{slug}/payment/paypal/cancel")
    public String paypalCancel(Authentication authentication, @PathVariable String slug, @RequestParam(required = false) String token, RedirectAttributes redirectAttributes) {
        try {
            payments.cancelPaypal(currentUser(authentication), token);
            redirectAttributes.addFlashAttribute("error", "PayPal checkout was cancelled.");
        } catch (BadRequestException | ResourceNotFoundException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/student/courses/" + slug + "/payment";
    }
    @GetMapping("/student/lessons/{publicId}")
    public String lesson(Authentication authentication, @PathVariable UUID publicId) {
        Lesson lesson = lessons.byPublicId(publicId);
        User student = currentUser(authentication);
        if (!canAccess(lesson, enrollments.hasActiveEnrollment(student, lesson.getModule().getCourse()))) {
            return "redirect:/student/courses/" + lesson.getModule().getCourse().getSlug() + "/payment";
        }
        return "redirect:/student/courses/" + lesson.getModule().getCourse().getSlug() + "/learn/" + publicId;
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
    private boolean canAccess(Lesson lesson, boolean hasActiveEnrollment) {
        return lesson.getModule().isFreePreview() || hasActiveEnrollment;
    }
    private void requireLessonAccess(User student, Lesson lesson) {
        Course course = lesson.getModule().getCourse();
        if (lesson.getModule().isFreePreview()) return;
        if (!enrollments.hasActiveEnrollment(student, course)) throw new AccessDeniedException("Active enrollment is required for this lesson.");
    }
    private User currentUser(Authentication authentication) { return users.findByEmail(authentication.getName()).orElseThrow(() -> new ResourceNotFoundException("User not found.")); }
    private String absolute(String path) { return ServletUriComponentsBuilder.fromCurrentContextPath().path(path).build().toUriString(); }
}
