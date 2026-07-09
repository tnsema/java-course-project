package com.thosem.abiijava.controller.auth;

import com.thosem.abiijava.dto.auth.RegisterRequest;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.DuplicateResourceException;
import com.thosem.abiijava.service.auth.RegistrationService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.dao.DataIntegrityViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.UUID;

@Controller
public class RegisterController {

    private static final Logger log = LoggerFactory.getLogger(RegisterController.class);
    private final RegistrationService registrationService;

    public RegisterController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping("/register")
    public String showRegisterPage(Model model) {
        if (!model.containsAttribute("registerRequest")) {
            model.addAttribute("registerRequest", new RegisterRequest());
        }
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(
            @Valid @ModelAttribute("registerRequest") RegisterRequest registerRequest,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        if (!bindingResult.hasFieldErrors("password")
                && !bindingResult.hasFieldErrors("confirmPassword")
                && registerRequest.getPassword() != null
                && !registerRequest.getPassword().equals(registerRequest.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch",
                    "Passwords do not match.");
        }
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }

        try {
            var result = registrationService.register(registerRequest);
            redirectAttributes.addFlashAttribute("success", result.verificationEmailSent()
                    ? "Account created. A verification code was sent to your email."
                    : "Account created, but the verification email could not be delivered. Sign in and request a new code.");
            return "redirect:/login";
        } catch (DuplicateResourceException ex) {
            bindingResult.rejectValue("email", "email.duplicate",
                    "An account already uses this email address. Sign in or use another email.");
            return "auth/register";
        } catch (BadRequestException ex) {
            String field = ex.getMessage().toLowerCase(java.util.Locale.ROOT).contains("match")
                    ? "confirmPassword" : "password";
            bindingResult.rejectValue(field, "password.invalid", ex.getMessage());
            return "auth/register";
        } catch (DataIntegrityViolationException ex) {
            log.warn("Registration database conflict for email {}", registerRequest.getEmail(), ex);
            bindingResult.rejectValue("email", "email.duplicate",
                    "An account already uses this email address. Sign in or use another email.");
            return "auth/register";
        } catch (RuntimeException ex) {
            String reference = UUID.randomUUID().toString().substring(0, 8).toUpperCase(java.util.Locale.ROOT);
            log.error("Registration failed unexpectedly. Reference {}", reference, ex);
            bindingResult.reject("registration.failed",
                    "We couldn't create your account right now. Please try again. Reference: " + reference);
            return "auth/register";
        }
    }
}
