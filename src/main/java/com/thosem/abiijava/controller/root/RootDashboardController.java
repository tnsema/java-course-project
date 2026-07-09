package com.thosem.abiijava.controller.root;

import com.thosem.abiijava.enums.NotificationStatus;
import com.thosem.abiijava.enums.instructor.InstructorApplicationStatus;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.repository.instructor.InstructorApplicationRepository;
import com.thosem.abiijava.repository.notification.NotificationRepository;
import org.springframework.ui.Model;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class RootDashboardController {

    private final UserRepository userRepository;
    private final InstructorApplicationRepository instructorApplicationRepository;
    private final NotificationRepository notificationRepository;

    public RootDashboardController(
            UserRepository userRepository,
            InstructorApplicationRepository instructorApplicationRepository,
            NotificationRepository notificationRepository
    ) {
        this.userRepository = userRepository;
        this.instructorApplicationRepository = instructorApplicationRepository;
        this.notificationRepository = notificationRepository;
    }

    @GetMapping("/root/dashboard")
    public String dashboard(Model model) {
        long totalUsers = userRepository.count();
        long rootUsers = userRepository.countByRolesName("ROOT");
        long admins = userRepository.countByRolesName("ADMIN");
        long instructors = userRepository.countByRolesName("INSTRUCTOR");
        long students = userRepository.countByRolesName("STUDENT");
        long instructorApplications = instructorApplicationRepository.count();
        long pendingInstructorApplications = instructorApplicationRepository.countByStatusIn(List.of(
                InstructorApplicationStatus.PENDING,
                InstructorApplicationStatus.UNDER_REVIEW,
                InstructorApplicationStatus.MORE_INFORMATION_REQUIRED
        ));
        long failedNotifications = notificationRepository.countByStatus(NotificationStatus.FAILED);
        long pendingNotifications = notificationRepository.countByStatus(NotificationStatus.PENDING);
        long activePeople = admins + instructors + students;
        int platformReadiness = totalUsers == 0 ? 0 : (int) Math.min(100, Math.round((activePeople * 100.0) / Math.max(totalUsers, 1)));

        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("rootUsers", rootUsers);
        model.addAttribute("admins", admins);
        model.addAttribute("instructors", instructors);
        model.addAttribute("students", students);
        model.addAttribute("instructorApplications", instructorApplications);
        model.addAttribute("pendingInstructorApplications", pendingInstructorApplications);
        model.addAttribute("failedNotifications", failedNotifications);
        model.addAttribute("pendingNotifications", pendingNotifications);
        model.addAttribute("platformReadiness", platformReadiness);
        return "root/dashboard";
    }
}
