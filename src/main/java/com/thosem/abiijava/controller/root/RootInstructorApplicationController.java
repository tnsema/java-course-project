package com.thosem.abiijava.controller.root;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.instructor.InstructorApplicationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
@RequestMapping("/root/instructor-applications")
@PreAuthorize("hasRole('ROOT')")
public class RootInstructorApplicationController {
    private final InstructorApplicationService service;
    private final UserRepository userRepository;

    public RootInstructorApplicationController(
            InstructorApplicationService service,
            UserRepository userRepository
    ) {
        this.service = service;
        this.userRepository = userRepository;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("applications", service.findAll());
        return "root/instructor-applications/list";
    }

    @GetMapping("/{publicId}")
    public String view(@PathVariable UUID publicId, Model model) {
        model.addAttribute("application", service.find(publicId));
        return "root/instructor-applications/view";
    }

    @PostMapping("/{publicId}/approve")
    public String approve(@PathVariable UUID publicId,
                          @RequestParam(required = false) String reviewNotes,
                          Authentication authentication,
                          RedirectAttributes redirect) {
        service.approve(publicId, currentUser(authentication), reviewNotes);
        redirect.addFlashAttribute("success", "Instructor application approved.");
        return redirectTo(publicId);
    }

    @PostMapping("/{publicId}/reject")
    public String reject(@PathVariable UUID publicId,
                         @RequestParam String reviewNotes,
                         Authentication authentication,
                         RedirectAttributes redirect) {
        service.reject(publicId, currentUser(authentication), reviewNotes);
        redirect.addFlashAttribute("success", "Instructor application rejected.");
        return redirectTo(publicId);
    }

    @PostMapping("/{publicId}/request-more-information")
    public String requestMoreInformation(@PathVariable UUID publicId,
                                         @RequestParam String reviewNotes,
                                         Authentication authentication,
                                         RedirectAttributes redirect) {
        service.requestMoreInformation(publicId, currentUser(authentication), reviewNotes);
        redirect.addFlashAttribute("success", "Information request sent.");
        return redirectTo(publicId);
    }

    private User currentUser(Authentication authentication) {
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated reviewer not found."));
    }

    private String redirectTo(UUID publicId) {
        return "redirect:/root/instructor-applications/" + publicId;
    }
}
