package com.thosem.abiijava.controller.auth;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.admin.AdminProvisioningService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@PreAuthorize("hasAuthority('PASSWORD_CHANGE_REQUIRED')")
public class InitialPasswordChangeController {
    private final AdminProvisioningService service;
    private final UserRepository userRepository;

    public InitialPasswordChangeController(
            AdminProvisioningService service, UserRepository userRepository) {
        this.service = service;
        this.userRepository = userRepository;
    }

    @GetMapping("/password/initial-change")
    public String form() {
        return "auth/initial-password-change";
    }

    @PostMapping("/password/initial-change")
    public String change(
            Authentication authentication,
            @RequestParam String currentPassword,
            @RequestParam String password,
            @RequestParam String confirmPassword,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        try {
            service.changeInitialPassword(
                    currentUser(authentication), currentPassword, password, confirmPassword);
            redirectAttributes.addFlashAttribute(
                    "success", "Password changed. Sign in again with your new password.");
            return "redirect:/login";
        } catch (BadRequestException ex) {
            model.addAttribute("error", ex.getMessage());
            return "auth/initial-password-change";
        }
    }

    private User currentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
    }
}
