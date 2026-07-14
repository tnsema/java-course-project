package com.thosem.abiijava.controller.instructor;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.enums.course.CourseStatus;
import com.thosem.abiijava.enums.learning.EnrollmentStatus;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.repository.course.CourseRepository;
import com.thosem.abiijava.repository.exam.ExamRepository;
import com.thosem.abiijava.repository.learning.EnrollmentRepository;
import com.thosem.abiijava.service.course.CourseModuleService;
import com.thosem.abiijava.service.course.LessonService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class InstructorDashboardController {
    private final UserRepository users;
    private final CourseRepository courseRepository;
    private final CourseModuleService modules;
    private final LessonService lessons;
    private final EnrollmentRepository enrollments;
    private final ExamRepository exams;

    public InstructorDashboardController(UserRepository users, CourseRepository courseRepository,
                                         CourseModuleService modules, LessonService lessons, EnrollmentRepository enrollments,
                                         ExamRepository exams) {
        this.users = users;
        this.courseRepository = courseRepository;
        this.modules = modules;
        this.lessons = lessons;
        this.enrollments = enrollments;
        this.exams = exams;
    }

    @GetMapping("/instructor/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        User instructor = currentUser(authentication);
        List<Course> courses = courseRepository.findByOwnerIdOrderByCreatedAtDesc(instructor.getId());
        long courseCount = courseRepository.countByOwnerId(instructor.getId());
        long publishedCourses = courseRepository.countByOwnerIdAndStatus(instructor.getId(), CourseStatus.PUBLISHED);
        long pendingReviewCourses = courseRepository.countByOwnerIdAndStatus(instructor.getId(), CourseStatus.PENDING_REVIEW);
        long totalEnrollments = enrollments.countByCourseOwnerId(instructor.getId());
        long activeEnrollments = enrollments.countByCourseOwnerIdAndStatus(instructor.getId(), EnrollmentStatus.ACTIVE);
        long moduleCount = courses.stream().mapToLong(modules::countByCourse).sum();
        long lessonCount = courses.stream().mapToLong(lessons::countByCourse).sum();
        long examCount = exams.countByCourseOwner(instructor);
        int publishedCourseRate = courseCount == 0 ? 0 : (int) Math.round(publishedCourses * 100.0 / courseCount);

        model.addAttribute("courseCount", courseCount);
        model.addAttribute("publishedCourses", publishedCourses);
        model.addAttribute("pendingReviewCourses", pendingReviewCourses);
        model.addAttribute("totalEnrollments", totalEnrollments);
        model.addAttribute("activeEnrollments", activeEnrollments);
        model.addAttribute("moduleCount", moduleCount);
        model.addAttribute("lessonCount", lessonCount);
        model.addAttribute("examCount", examCount);
        model.addAttribute("publishedCourseRate", publishedCourseRate);
        model.addAttribute("publishRate", publishedCourseRate);
        model.addAttribute("recentCourses", courses.stream().limit(4).toList());
        return "instructor/dashboard";
    }

    private User currentUser(Authentication authentication) {
        return users.findByEmail(authentication.getName()).orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }
}
