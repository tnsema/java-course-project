package com.thosem.abiijava.controller.auth;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.account.AccountNavigationService;
import com.thosem.abiijava.service.verification.VerificationCodeService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PasswordUpdateController {

    private final VerificationCodeService verificationCodeService;
    private final UserRepository userRepository;
    private final AccountNavigationService accountNavigationService;

    public PasswordUpdateController(VerificationCodeService verificationCodeService, UserRepository userRepository, AccountNavigationService accountNavigationService) {
        this.verificationCodeService = verificationCodeService;
        this.userRepository = userRepository;
        this.accountNavigationService = accountNavigationService;
    }

    @GetMapping("/password/update")
    public String showPasswordUpdate() {
        return "auth/update-password";
    }

    @PostMapping("/password/update/send")
    public String sendPasswordUpdateCode(Authentication authentication, RedirectAttributes redirectAttributes) {
        verificationCodeService.sendPasswordUpdateCode(currentUser(authentication));
        redirectAttributes.addFlashAttribute("success", "A 6 digit code was sent using your preferred channel.");
        return "redirect:/password/update";
    }

    @PostMapping("/password/update")
    public String updatePassword(
            Authentication authentication,
            @RequestParam String currentPassword,
            @RequestParam String code,
            @RequestParam String password,
            @RequestParam String confirmPassword,
            RedirectAttributes redirectAttributes,
            Model model
    ) {
        try {
            verificationCodeService.updatePassword(currentUser(authentication), currentPassword, code, password, confirmPassword);
            redirectAttributes.addFlashAttribute("success", "Password updated successfully.");
            return "redirect:" + accountNavigationService.dashboardUrl(authentication);
        } catch (BadRequestException ex) {
            model.addAttribute("error", ex.getMessage());
            return "auth/update-password";
        }
    }

    private User currentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }
}
