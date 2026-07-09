package com.thosem.abiijava.controller.auth;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.verification.VerificationCodeService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class VerificationController {

    private final VerificationCodeService verificationCodeService;
    private final UserRepository userRepository;

    public VerificationController(VerificationCodeService verificationCodeService, UserRepository userRepository) {
        this.verificationCodeService = verificationCodeService;
        this.userRepository = userRepository;
    }

    @GetMapping("/verify/email")
    public String showEmailVerification() {
        return "auth/verify-email";
    }

    @PostMapping("/verify/email/send")
    public String sendEmailVerification(Authentication authentication, RedirectAttributes redirectAttributes) {
        try {
            boolean delivered = verificationCodeService.sendEmailVerificationCode(currentUser(authentication));
            if (delivered) {
                redirectAttributes.addFlashAttribute("success", "A 6 digit code was sent to your email.");
            } else {
                redirectAttributes.addFlashAttribute("error",
                        "We could not reach the email provider. Check your connection and try again shortly.");
            }
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/verify/email";
    }

    @PostMapping("/verify/email")
    public String verifyEmail(
            Authentication authentication,
            @RequestParam String code,
            RedirectAttributes redirectAttributes,
            Model model
    ) {
        try {
            verificationCodeService.verifyEmail(currentUser(authentication), code);
            redirectAttributes.addFlashAttribute("success", "Email verified successfully.");
            return "redirect:/";
        } catch (BadRequestException ex) {
            model.addAttribute("error", ex.getMessage());
            return "auth/verify-email";
        }
    }

    @GetMapping("/verify/phone")
    public String showPhoneVerification() {
        return "auth/verify-phone";
    }

    @PostMapping("/verify/phone/send")
    public String sendPhoneVerification(
            Authentication authentication,
            RedirectAttributes redirectAttributes
    ) {
        try {
            verificationCodeService.sendPhoneVerificationCode(currentUser(authentication));
            redirectAttributes.addFlashAttribute("success", "A 6 digit code was sent to your phone.");
        } catch (BadRequestException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/verify/phone";
    }

    @PostMapping("/verify/phone")
    public String verifyPhone(
            Authentication authentication,
            @RequestParam String code,
            RedirectAttributes redirectAttributes,
            Model model
    ) {
        try {
            verificationCodeService.verifyPhone(currentUser(authentication), code);
            redirectAttributes.addFlashAttribute("success", "Phone verified successfully.");
            return "redirect:/";
        } catch (BadRequestException ex) {
            model.addAttribute("error", ex.getMessage());
            return "auth/verify-phone";
        }
    }

    private User currentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));
    }
}
