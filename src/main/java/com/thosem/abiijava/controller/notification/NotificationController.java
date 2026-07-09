package com.thosem.abiijava.controller.notification;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.notification.NotificationService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class NotificationController {

    private final NotificationService notificationService;
    private final UserRepository userRepository;

    public NotificationController(NotificationService notificationService, UserRepository userRepository) {
        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }

    @GetMapping("/notifications")
    public String index(Authentication authentication, Model model) {
        User user = currentUser(authentication);
        model.addAttribute("notifications", notificationService.findForUser(user));
        model.addAttribute("unreadCount", notificationService.countUnreadForUser(user));
        return "notifications/index";
    }

    @PostMapping("/notifications/{id}/read")
    public String markAsRead(@PathVariable java.util.UUID id, Authentication authentication) {
        notificationService.markAsRead(id, currentUser(authentication));
        return "redirect:/notifications";
    }

    @PostMapping("/notifications/read-all")
    public String markAllAsRead(Authentication authentication) {
        notificationService.markAllAsRead(currentUser(authentication));
        return "redirect:/notifications";
    }

    private User currentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
    }
}
