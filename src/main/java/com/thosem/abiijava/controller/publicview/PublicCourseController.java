package com.thosem.abiijava.controller.publicview;

import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.enums.course.CourseStatus;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.service.course.CourseModuleService;
import com.thosem.abiijava.service.course.CourseService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class PublicCourseController {
    private final CourseService courses;
    private final CourseModuleService modules;
    public PublicCourseController(CourseService courses, CourseModuleService modules) { this.courses = courses; this.modules = modules; }
    @GetMapping("/courses")
    public String list(Model model) {
        model.addAttribute("courses", courses.publishedCourses());
        return "public/courses/list";
    }
    @GetMapping("/courses/{slug}")
    public String detail(@PathVariable String slug, Model model) {
        Course course = courses.bySlug(slug);
        if (course.getStatus() != CourseStatus.PUBLISHED) throw new ResourceNotFoundException("Course not found.");
        model.addAttribute("course", course);
        model.addAttribute("modules", modules.byCourse(course));
        model.addAttribute("outcomes", courses.outcomes(course));
        model.addAttribute("requirements", courses.requirements(course));
        model.addAttribute("prerequisites", courses.prerequisites(course));
        return "public/courses/detail";
    }
}
