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

@Controller
public class RegisterController {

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
        if (bindingResult.hasErrors()) {
            return "auth/register";
        }

        try {
            registrationService.register(registerRequest);
            redirectAttributes.addFlashAttribute("success", "Account created successfully. Please sign in.");
            return "redirect:/login";
        } catch (DuplicateResourceException | BadRequestException ex) {
            model.addAttribute("error", ex.getMessage());
            return "auth/register";
        }
    }
}
