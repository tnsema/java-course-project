package com.thosem.abiijava.controller.auth;

import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.service.verification.VerificationCodeService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PasswordResetController {

    private final VerificationCodeService verificationCodeService;

    public PasswordResetController(VerificationCodeService verificationCodeService) {
        this.verificationCodeService = verificationCodeService;
    }

    @GetMapping("/forgot-password")
    public String showForgotPassword() {
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String sendResetCode(@RequestParam String identifier, RedirectAttributes redirectAttributes) {
        verificationCodeService.sendPasswordResetCode(identifier);
        redirectAttributes.addFlashAttribute("success", "If the account exists, a 6 digit reset code has been sent.");
        redirectAttributes.addFlashAttribute("identifier", identifier);
        return "redirect:/reset-password";
    }

    @GetMapping("/reset-password")
    public String showResetPassword(Model model) {
        if (!model.containsAttribute("identifier")) {
            model.addAttribute("identifier", "");
        }
        return "auth/reset-password";
    }

    @PostMapping("/reset-password")
    public String resetPassword(
            @RequestParam String identifier,
            @RequestParam String code,
            @RequestParam String password,
            @RequestParam String confirmPassword,
            RedirectAttributes redirectAttributes,
            Model model
    ) {
        try {
            verificationCodeService.resetPassword(identifier, code, password, confirmPassword);
            redirectAttributes.addFlashAttribute("success", "Password updated. Please sign in.");
            return "redirect:/login";
        } catch (BadRequestException ex) {
            model.addAttribute("error", ex.getMessage());
            model.addAttribute("identifier", identifier);
            return "auth/reset-password";
        }
    }
}
