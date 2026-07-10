package com.thosem.abiijava.controller.instructor;

import com.thosem.abiijava.dto.course.ModuleRequest;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.course.CourseModuleService;
import com.thosem.abiijava.service.course.CourseService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
public class InstructorModuleController {
    private final CourseService courses; private final CourseModuleService modules; private final UserRepository users;
    public InstructorModuleController(CourseService courses, CourseModuleService modules, UserRepository users) { this.courses = courses; this.modules = modules; this.users = users; }
    @GetMapping("/instructor/courses/{coursePublicId}/modules")
    public String list(Authentication authentication, @PathVariable UUID coursePublicId, Model model) {
        Course course = courses.byPublicId(coursePublicId); courses.requireOwner(currentUser(authentication), course);
        model.addAttribute("course", course); model.addAttribute("modules", modules.byCourse(course));
        return "instructor/modules/list";
    }
    @GetMapping("/instructor/courses/{coursePublicId}/modules/create")
    public String createForm(Authentication authentication, @PathVariable UUID coursePublicId, Model model) {
        Course course = courses.byPublicId(coursePublicId); courses.requireOwner(currentUser(authentication), course);
        model.addAttribute("course", course); model.addAttribute("moduleRequest", new ModuleRequest());
        return "instructor/modules/create";
    }
    @PostMapping("/instructor/courses/{coursePublicId}/modules")
    public String create(Authentication authentication, @PathVariable UUID coursePublicId, @Valid @ModelAttribute ModuleRequest moduleRequest, BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
        Course course = courses.byPublicId(coursePublicId); courses.requireOwner(currentUser(authentication), course);
        if (bindingResult.hasErrors()) { model.addAttribute("course", course); return "instructor/modules/create"; }
        modules.create(currentUser(authentication), coursePublicId, moduleRequest);
        redirectAttributes.addFlashAttribute("success", "Module added.");
        return "redirect:/instructor/courses/" + coursePublicId + "/modules";
    }
    @GetMapping("/instructor/modules/{modulePublicId}")
    public String view(Authentication authentication, @PathVariable UUID modulePublicId, Model model) {
        var module = modules.byPublicId(modulePublicId); courses.requireOwner(currentUser(authentication), module.getCourse());
        model.addAttribute("module", module);
        return "instructor/modules/view";
    }
    @GetMapping("/instructor/modules/{modulePublicId}/edit")
    public String edit(Authentication authentication, @PathVariable UUID modulePublicId, Model model) {
        var module = modules.byPublicId(modulePublicId); courses.requireOwner(currentUser(authentication), module.getCourse());
        model.addAttribute("module", module); model.addAttribute("moduleRequest", modules.toRequest(module));
        return "instructor/modules/edit";
    }
    @PostMapping("/instructor/modules/{modulePublicId}/update")
    public String update(Authentication authentication, @PathVariable UUID modulePublicId, @Valid @ModelAttribute ModuleRequest moduleRequest, BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
        var module = modules.byPublicId(modulePublicId); courses.requireOwner(currentUser(authentication), module.getCourse());
        if (bindingResult.hasErrors()) { model.addAttribute("module", module); return "instructor/modules/edit"; }
        modules.update(currentUser(authentication), modulePublicId, moduleRequest);
        redirectAttributes.addFlashAttribute("success", "Module updated.");
        return "redirect:/instructor/modules/" + modulePublicId;
    }
    private User currentUser(Authentication authentication) { return users.findByEmail(authentication.getName()).orElseThrow(() -> new ResourceNotFoundException("User not found.")); }
}
