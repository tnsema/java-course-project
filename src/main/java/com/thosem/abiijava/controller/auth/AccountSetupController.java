package com.thosem.abiijava.controller.auth;

import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.service.instructor.InstructorApplicationService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AccountSetupController {
    private final InstructorApplicationService service;

    public AccountSetupController(InstructorApplicationService service) {
        this.service = service;
    }

    @GetMapping("/account-setup")
    public String form(@RequestParam String token, Model model) {
        model.addAttribute("token", token);
        return "auth/account-setup";
    }

    @PostMapping("/account-setup")
    public String complete(@RequestParam String token, @RequestParam String password,
                           @RequestParam String confirmPassword, Model model,
                           RedirectAttributes redirectAttributes) {
        try {
            service.completeAccountSetup(token, password, confirmPassword);
            redirectAttributes.addFlashAttribute("success", "Account setup complete. You can now sign in.");
            return "redirect:/login";
        } catch (BadRequestException ex) {
            model.addAttribute("token", token);
            model.addAttribute("error", ex.getMessage());
            return "auth/account-setup";
        }
    }
}
