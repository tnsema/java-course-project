package com.thosem.abiijava.controller.root;

import com.thosem.abiijava.dto.admin.CreateAdminRequest;
import com.thosem.abiijava.exception.DuplicateResourceException;
import com.thosem.abiijava.service.admin.AdminProvisioningService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@PreAuthorize("hasRole('ROOT')")
public class AdminCreationController {
    private final AdminProvisioningService service;

    public AdminCreationController(AdminProvisioningService service) {
        this.service = service;
    }

    @GetMapping("/root/admins/create")
    public String form(Model model) {
        if (!model.containsAttribute("createAdminRequest")) {
            model.addAttribute("createAdminRequest", new CreateAdminRequest());
        }
        return "root/admins/create";
    }

    @PostMapping("/root/admins")
    public String create(
            @Valid @ModelAttribute("createAdminRequest") CreateAdminRequest request,
            BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes
    ) {
        if (bindingResult.hasErrors()) return "root/admins/create";
        try {
            service.createAdmin(request);
            redirectAttributes.addFlashAttribute(
                    "success", "Administrator created. Temporary credentials were emailed securely.");
            return "redirect:/root/admins/create";
        } catch (DuplicateResourceException ex) {
            model.addAttribute("error", ex.getMessage());
            return "root/admins/create";
        }
    }
}
