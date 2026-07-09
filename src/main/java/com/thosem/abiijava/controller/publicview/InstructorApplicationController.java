package com.thosem.abiijava.controller.publicview;

import com.thosem.abiijava.dto.instructor.InstructorApplicationRequest;
import com.thosem.abiijava.exception.DuplicateResourceException;
import com.thosem.abiijava.service.instructor.InstructorApplicationService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import com.thosem.abiijava.exception.BadRequestException;
import java.util.UUID;

@Controller
public class InstructorApplicationController {
    private final InstructorApplicationService service;

    public InstructorApplicationController(InstructorApplicationService service) {
        this.service = service;
    }

    @GetMapping("/become-instructor")
    public String form(Model model) {
        if (!model.containsAttribute("applicationRequest")) {
            model.addAttribute("applicationRequest", new InstructorApplicationRequest());
        }
        model.addAttribute("formAction", "/become-instructor");
        model.addAttribute("editing", false);
        return "public/become-instructor";
    }

    @PostMapping("/become-instructor")
    public String submit(
            @Valid @ModelAttribute("applicationRequest") InstructorApplicationRequest request,
            BindingResult bindingResult,
            Model model
    ) {
        if (bindingResult.hasErrors()) return "public/become-instructor";
        try {
            service.submit(request);
            return "redirect:/become-instructor/success";
        } catch (DuplicateResourceException ex) {
            model.addAttribute("error", ex.getMessage());
            return "public/become-instructor";
        }
    }

    @GetMapping("/become-instructor/{publicId}/edit")
    public String edit(@PathVariable UUID publicId, @RequestParam String token, Model model) {
        model.addAttribute("applicationRequest", service.loadForResubmission(publicId, token));
        model.addAttribute("formAction", "/become-instructor/" + publicId + "/resubmit");
        model.addAttribute("editing", true);
        model.addAttribute("applicantToken", token);
        return "public/become-instructor";
    }

    @PostMapping("/become-instructor/{publicId}/resubmit")
    public String resubmit(
            @PathVariable UUID publicId,
            @RequestParam String applicantToken,
            @Valid @ModelAttribute("applicationRequest") InstructorApplicationRequest request,
            BindingResult bindingResult,
            Model model
    ) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("formAction", "/become-instructor/" + publicId + "/resubmit");
            model.addAttribute("editing", true);
            model.addAttribute("applicantToken", applicantToken);
            return "public/become-instructor";
        }
        service.resubmit(publicId, applicantToken, request);
        return "redirect:/become-instructor/success";
    }

    @GetMapping("/become-instructor/success")
    public String success() {
        return "public/instructor-application-success";
    }
}
