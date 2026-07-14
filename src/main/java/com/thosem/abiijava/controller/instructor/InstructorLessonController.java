package com.thosem.abiijava.controller.instructor;

import com.thosem.abiijava.dto.course.LessonRequest;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.CourseModule;
import com.thosem.abiijava.entity.course.Lesson;
import com.thosem.abiijava.enums.course.LessonType;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.UserRepository;
import com.thosem.abiijava.service.course.CourseModuleService;
import com.thosem.abiijava.service.course.CourseService;
import com.thosem.abiijava.service.course.LessonService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.UUID;

@Controller
public class InstructorLessonController {
    private final CourseModuleService modules; private final LessonService lessons; private final CourseService courses; private final UserRepository users;
    public InstructorLessonController(CourseModuleService modules, LessonService lessons, CourseService courses, UserRepository users) { this.modules = modules; this.lessons = lessons; this.courses = courses; this.users = users; }
    @GetMapping("/instructor/modules/{modulePublicId}/lessons")
    public String list(Authentication authentication, @PathVariable UUID modulePublicId, Model model) {
        CourseModule module = modules.byPublicId(modulePublicId); courses.requireOwner(currentUser(authentication), module.getCourse());
        model.addAttribute("module", module); model.addAttribute("lessons", lessons.byModule(module));
        return "instructor/lessons/list";
    }
    @GetMapping("/instructor/modules/{modulePublicId}/lessons/create")
    public String create(Authentication authentication, @PathVariable UUID modulePublicId, Model model) {
        CourseModule module = modules.byPublicId(modulePublicId); courses.requireOwner(currentUser(authentication), module.getCourse());
        LessonRequest lessonRequest = new LessonRequest();
        lessonRequest.setLessonType(null);
        model.addAttribute("module", module); model.addAttribute("lessonRequest", lessonRequest); model.addAttribute("lessonTypes", LessonType.values()); model.addAttribute("mediaRequired", true);
        return "instructor/lessons/create";
    }

    @GetMapping("/instructor/lessons/type-fields")
    public String typeFields(@RequestParam(defaultValue = "RICH_TEXT") LessonType lessonType, Model model) {
        model.addAttribute("lessonType", lessonType);
        LessonRequest lessonRequest = new LessonRequest();
        lessonRequest.setLessonType(lessonType);
        model.addAttribute("lessonRequest", lessonRequest);
        model.addAttribute("mediaRequired", true);
        return "fragments/lesson/lesson-type-fields :: fields";
    }

    @PostMapping("/instructor/modules/{modulePublicId}/lessons")
    public String store(Authentication authentication, @PathVariable UUID modulePublicId, @Valid @ModelAttribute LessonRequest lessonRequest, BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
        CourseModule module = modules.byPublicId(modulePublicId);
        if (bindingResult.hasErrors()) return createForm(model, module, lessonRequest, true);
        Lesson lesson;
        try {
            lesson = lessons.create(currentUser(authentication), modulePublicId, lessonRequest);
        } catch (BadRequestException ex) {
            bindingResult.rejectValue(fieldFor(lessonRequest.getLessonType()), "lesson.type.invalid", ex.getMessage());
            return createForm(model, module, lessonRequest, true);
        }
        redirectAttributes.addFlashAttribute("success", "Lesson added.");
        return "redirect:/instructor/lessons/" + lesson.getPublicId();
    }
    @GetMapping("/instructor/lessons/{lessonPublicId}")
    public String view(Authentication authentication, @PathVariable UUID lessonPublicId, Model model) {
        Lesson lesson = lessons.byPublicId(lessonPublicId); courses.requireOwner(currentUser(authentication), lesson.getModule().getCourse());
        model.addAttribute("lesson", lesson);
        return "instructor/lessons/view";
    }
    @GetMapping("/instructor/lessons/{lessonPublicId}/edit")
    public String edit(Authentication authentication, @PathVariable UUID lessonPublicId, Model model) {
        Lesson lesson = lessons.byPublicId(lessonPublicId); courses.requireOwner(currentUser(authentication), lesson.getModule().getCourse());
        model.addAttribute("lesson", lesson); model.addAttribute("module", lesson.getModule()); model.addAttribute("lessonType", lesson.getLessonType()); model.addAttribute("mediaRequired", false);
        model.addAttribute("lessonRequest", lessons.toRequest(lesson)); model.addAttribute("lessonTypes", LessonType.values());
        return "instructor/lessons/edit";
    }
    @PostMapping("/instructor/lessons/{lessonPublicId}/update")
    public String update(Authentication authentication, @PathVariable UUID lessonPublicId, @Valid @ModelAttribute LessonRequest lessonRequest, BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
        Lesson lesson = lessons.byPublicId(lessonPublicId);
        if (bindingResult.hasErrors()) return editForm(model, lesson, lessonRequest, false);
        try {
            lessons.update(currentUser(authentication), lessonPublicId, lessonRequest);
        } catch (BadRequestException ex) {
            bindingResult.rejectValue(fieldFor(lessonRequest.getLessonType()), "lesson.type.invalid", ex.getMessage());
            return editForm(model, lesson, lessonRequest, false);
        }
        redirectAttributes.addFlashAttribute("success", "Lesson updated.");
        return "redirect:/instructor/lessons/" + lessonPublicId;
    }

    private String createForm(Model model, CourseModule module, LessonRequest lessonRequest, boolean mediaRequired) {
        model.addAttribute("module", module);
        model.addAttribute("lessonRequest", lessonRequest);
        model.addAttribute("lessonType", lessonRequest.getLessonType());
        model.addAttribute("lessonTypes", LessonType.values());
        model.addAttribute("mediaRequired", mediaRequired);
        return "instructor/lessons/create";
    }

    private String editForm(Model model, Lesson lesson, LessonRequest lessonRequest, boolean mediaRequired) {
        model.addAttribute("lesson", lesson);
        model.addAttribute("module", lesson.getModule());
        model.addAttribute("lessonRequest", lessonRequest);
        model.addAttribute("lessonType", lessonRequest.getLessonType());
        model.addAttribute("mediaRequired", mediaRequired);
        model.addAttribute("lessonTypes", LessonType.values());
        return "instructor/lessons/edit";
    }

    private String fieldFor(LessonType lessonType) {
        if (lessonType == LessonType.RICH_TEXT) return "contentText";
        if (lessonType == LessonType.YOUTUBE_EMBED) return "externalUrl";
        if (lessonType == LessonType.VIDEO_UPLOAD || lessonType == LessonType.PDF_DOCUMENT || lessonType == LessonType.IMAGE) return "mediaFile";
        return "lessonType";
    }

    private User currentUser(Authentication authentication) { return users.findByEmail(authentication.getName()).orElseThrow(() -> new ResourceNotFoundException("User not found.")); }
}
