package com.thosem.abiijava.service.course;

import com.thosem.abiijava.dto.course.ModuleRequest;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.CourseModule;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.course.CourseModuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CourseModuleService {
    private final CourseModuleRepository modules;
    private final CourseService courseService;
    public CourseModuleService(CourseModuleRepository modules, CourseService courseService) { this.modules = modules; this.courseService = courseService; }
    public CourseModule byPublicId(UUID publicId) { return modules.findByPublicId(publicId).orElseThrow(() -> new ResourceNotFoundException("Module not found.")); }
    public List<CourseModule> byCourse(Course course) { return modules.findByCourseOrderBySortOrderAsc(course); }
    public long countByCourse(Course course) { return modules.countByCourse(course); }
    @Transactional
    public CourseModule create(User actor, UUID coursePublicId, ModuleRequest request) {
        Course course = courseService.byPublicId(coursePublicId);
        courseService.requireOwner(actor, course);
        return modules.save(new CourseModule(course, request.getTitle().trim(), request.getDescription(), request.getFinalOverview(), request.isFreePreview(), request.getSortOrder()));
    }
    @Transactional
    public CourseModule update(User actor, UUID modulePublicId, ModuleRequest request) {
        CourseModule module = byPublicId(modulePublicId);
        courseService.requireOwner(actor, module.getCourse());
        module.update(request.getTitle().trim(), request.getDescription(), request.getFinalOverview(), request.isFreePreview(), request.getSortOrder());
        return modules.save(module);
    }
    public ModuleRequest toRequest(CourseModule module) {
        ModuleRequest request = new ModuleRequest();
        request.setTitle(module.getTitle());
        request.setDescription(module.getDescription());
        request.setFinalOverview(module.getFinalOverview());
        request.setFreePreview(module.isFreePreview());
        request.setSortOrder(module.getSortOrder());
        return request;
    }
}
