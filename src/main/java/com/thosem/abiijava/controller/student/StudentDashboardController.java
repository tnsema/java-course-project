package com.thosem.abiijava.controller.student;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.enums.learning.EnrollmentStatus;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.repository.certificate.CertificateRepository;
import com.thosem.abiijava.repository.learning.CourseProgressRepository;
import com.thosem.abiijava.repository.learning.EnrollmentRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class StudentDashboardController {
    private final UserRepository users;
    private final EnrollmentRepository enrollments;
    private final CourseProgressRepository progress;
    private final CertificateRepository certificates;

    public StudentDashboardController(UserRepository users, EnrollmentRepository enrollments,
                                      CourseProgressRepository progress, CertificateRepository certificates) {
        this.users = users;
        this.enrollments = enrollments;
        this.progress = progress;
        this.certificates = certificates;
    }

    @GetMapping("/student/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        User student = currentUser(authentication);
        long totalEnrollments = enrollments.countByStudentId(student.getId());
        long activeEnrollments = enrollments.countByStudentIdAndStatus(student.getId(), EnrollmentStatus.ACTIVE);
        long completedEnrollments = enrollments.countByStudentIdAndStatus(student.getId(), EnrollmentStatus.COMPLETED);
        long paidEnrollments = activeEnrollments + completedEnrollments;
        long pendingPayments = enrollments.countByStudentIdAndStatus(student.getId(), EnrollmentStatus.PENDING_PAYMENT);
        long progressRecords = progress.countByStudent(student);
        long certificateCount = certificates.countByStudent(student);
        int paidCourseRate = totalEnrollments == 0 ? 0 : (int) Math.round(paidEnrollments * 100.0 / totalEnrollments);

        model.addAttribute("totalEnrollments", totalEnrollments);
        model.addAttribute("activeEnrollments", activeEnrollments);
        model.addAttribute("paidEnrollments", paidEnrollments);
        model.addAttribute("pendingPayments", pendingPayments);
        model.addAttribute("progressRecords", progressRecords);
        model.addAttribute("certificateCount", certificateCount);
        model.addAttribute("paidCourseRate", paidCourseRate);
        model.addAttribute("learningReadiness", paidCourseRate);
        model.addAttribute("recentEnrollments", enrollments.findByStudentIdOrderByEnrolledAtDesc(student.getId()).stream().limit(4).toList());
        return "student/dashboard";
    }

    private User currentUser(Authentication authentication) {
        return users.findByEmail(authentication.getName()).orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }
}
