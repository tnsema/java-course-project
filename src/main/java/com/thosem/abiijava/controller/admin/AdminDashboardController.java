package com.thosem.abiijava.controller.admin;

import com.thosem.abiijava.enums.NotificationStatus;
import com.thosem.abiijava.enums.course.CourseStatus;
import com.thosem.abiijava.enums.instructor.InstructorApplicationStatus;
import com.thosem.abiijava.enums.learning.EnrollmentStatus;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.repository.course.CourseRepository;
import com.thosem.abiijava.repository.instructor.InstructorApplicationRepository;
import com.thosem.abiijava.repository.learning.EnrollmentRepository;
import com.thosem.abiijava.repository.notification.NotificationRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class AdminDashboardController {
    private final UserRepository users;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final InstructorApplicationRepository applications;
    private final NotificationRepository notifications;

    public AdminDashboardController(UserRepository users, CourseRepository courses, EnrollmentRepository enrollments,
                                    InstructorApplicationRepository applications, NotificationRepository notifications) {
        this.users = users;
        this.courses = courses;
        this.enrollments = enrollments;
        this.applications = applications;
        this.notifications = notifications;
    }

    @GetMapping("/admin/dashboard")
    public String dashboard(Model model) {
        long students = users.countByRolesName("STUDENT");
        long instructors = users.countByRolesName("INSTRUCTOR");
        long publishedCourses = courses.countByStatus(CourseStatus.PUBLISHED);
        long pendingCourses = courses.countByStatus(CourseStatus.PENDING_REVIEW);
        long totalEnrollments = enrollments.count();
        long pendingPayments = enrollments.countByStatus(EnrollmentStatus.PENDING_PAYMENT);
        long pendingApplications = applications.countByStatusIn(List.of(
                InstructorApplicationStatus.PENDING,
                InstructorApplicationStatus.UNDER_REVIEW,
                InstructorApplicationStatus.MORE_INFORMATION_REQUIRED
        ));
        long failedNotifications = notifications.countByStatus(NotificationStatus.FAILED);
        long pendingNotifications = notifications.countByStatus(NotificationStatus.PENDING);
        int courseReadiness = publishedCourses + pendingCourses == 0 ? 0 : (int) Math.round(publishedCourses * 100.0 / (publishedCourses + pendingCourses));

        model.addAttribute("students", students);
        model.addAttribute("instructors", instructors);
        model.addAttribute("publishedCourses", publishedCourses);
        model.addAttribute("pendingCourses", pendingCourses);
        model.addAttribute("totalEnrollments", totalEnrollments);
        model.addAttribute("pendingPayments", pendingPayments);
        model.addAttribute("pendingApplications", pendingApplications);
        model.addAttribute("failedNotifications", failedNotifications);
        model.addAttribute("pendingNotifications", pendingNotifications);
        model.addAttribute("courseReadiness", courseReadiness);
        model.addAttribute("reviewableCourses", courses.findByStatusNotOrderByCreatedAtDesc(CourseStatus.DRAFT).stream().limit(5).toList());
        return "admin/dashboard";
    }
}
