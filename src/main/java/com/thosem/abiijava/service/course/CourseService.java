package com.thosem.abiijava.service.course;

import com.thosem.abiijava.dto.course.CourseRequest;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.*;
import com.thosem.abiijava.enums.course.CourseStatus;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.InvalidCourseStateException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.course.*;
import com.thosem.abiijava.service.storage.FileStorageService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

@Service
public class CourseService {
    private final CourseRepository courses;
    private final CourseOutcomeRepository outcomes;
    private final CourseRequirementRepository requirements;
    private final CoursePrerequisiteRepository prerequisites;
    private final CourseReviewRepository reviews;
    private final FileStorageService storage;

    public CourseService(CourseRepository courses, CourseOutcomeRepository outcomes, CourseRequirementRepository requirements,
                         CoursePrerequisiteRepository prerequisites, CourseReviewRepository reviews, FileStorageService storage) {
        this.courses = courses; this.outcomes = outcomes; this.requirements = requirements; this.prerequisites = prerequisites; this.reviews = reviews; this.storage = storage;
    }

    public List<Course> publishedCourses() { return courses.findByStatusOrderByCreatedAtDesc(CourseStatus.PUBLISHED); }
    public List<Course> allCourses() { return courses.findAllByOrderByCreatedAtDesc(); }
    public List<Course> reviewableCourses() { return courses.findByStatusNotOrderByCreatedAtDesc(CourseStatus.DRAFT); }
    public List<Course> ownedCourses(User owner) { return courses.findByOwnerOrderByCreatedAtDesc(owner); }
    public Course byPublicId(UUID publicId) { return courses.findByPublicId(publicId).orElseThrow(() -> new ResourceNotFoundException("Course not found.")); }
    public Course bySlug(String slug) { return courses.findBySlug(slug).orElseThrow(() -> new ResourceNotFoundException("Course not found.")); }

    @Transactional
    public Course create(User owner, CourseRequest request) {
        if (hasRole(owner, "ROOT")) throw new AccessDeniedException("ROOT users cannot create courses.");
        String slug = uniqueSlug(request.getTitle(), null);
        Course course = new Course(owner, clean(request.getTitle()), slug, clean(request.getShortDescription()), request.getDescription(),
                request.getPrice(), request.getCurrencyCode(), request.getLevel(), storage.storeCourseImage(request.getCourseImage()));
        Course saved = courses.save(course);
        replaceLists(saved, request);
        return saved;
    }

    @Transactional
    public Course update(User actor, UUID publicId, CourseRequest request) {
        Course course = byPublicId(publicId);
        requireOwner(actor, course);
        if (course.getStatus() == CourseStatus.REJECTED) throw new InvalidCourseStateException("Rejected courses are closed and cannot be edited.");
        String slug = uniqueSlug(request.getTitle(), publicId);
        course.update(clean(request.getTitle()), slug, clean(request.getShortDescription()), request.getDescription(),
                request.getPrice(), request.getCurrencyCode(), request.getLevel(), storage.storeCourseImage(request.getCourseImage()));
        Course saved = courses.save(course);
        replaceLists(saved, request);
        return saved;
    }

    @Transactional
    public void submitForReview(User actor, UUID publicId, CourseModuleService modules, LessonService lessons) {
        Course course = byPublicId(publicId);
        requireOwner(actor, course);
        if (course.getStatus() == CourseStatus.REJECTED) throw new InvalidCourseStateException("Rejected courses are closed and cannot be submitted again.");
        if (modules.countByCourse(course) < 1) throw new BadRequestException("Add at least one module before submitting for review.");
        if (!lessons.allModulesHaveLessons(course)) throw new BadRequestException("Every module must have at least one lesson before review.");
        course.submitForReview();
        courses.save(course);
    }

    public void requireOwner(User actor, Course course) {
        if (!course.getOwner().getId().equals(actor.getId())) throw new AccessDeniedException("You can only manage your own courses.");
    }

    public boolean hasRole(User user, String role) { return user.getRoles().stream().anyMatch(r -> role.equals(r.getName())); }

    public List<CourseOutcome> outcomes(Course course) { return outcomes.findByCourseOrderBySortOrderAsc(course); }
    public List<CourseRequirement> requirements(Course course) { return requirements.findByCourseOrderBySortOrderAsc(course); }
    public List<CoursePrerequisite> prerequisites(Course course) { return prerequisites.findByCourseOrderBySortOrderAsc(course); }
    public List<CourseReview> reviews(Course course) { return reviews.findByCourseOrderByCreatedAtDesc(course); }
    public CourseRequest toRequest(Course course) {
        CourseRequest request = new CourseRequest();
        request.setTitle(course.getTitle());
        request.setShortDescription(course.getShortDescription());
        request.setDescription(course.getDescription());
        request.setLevel(course.getLevel());
        request.setPrice(course.getPrice());
        request.setCurrencyCode(course.getCurrencyCode());
        request.setOutcomes(outcomes(course).stream().map(CourseOutcome::getText).toList());
        request.setRequirements(requirements(course).stream().map(CourseRequirement::getText).toList());
        request.setPrerequisites(prerequisites(course).stream().map(CoursePrerequisite::getText).toList());
        return request;
    }

    private void replaceLists(Course course, CourseRequest request) {
        outcomes.deleteByCourse(course); requirements.deleteByCourse(course); prerequisites.deleteByCourse(course);
        saveList(course, request.getOutcomes(), "outcome");
        saveList(course, request.getRequirements(), "requirement");
        saveList(course, request.getPrerequisites(), "prerequisite");
    }
    private void saveList(Course course, List<String> values, String type) {
        if (values == null) return;
        int[] index = {0};
        values.stream().filter(v -> v != null && !v.isBlank()).map(String::trim).forEach(text -> {
            if (type.equals("outcome")) outcomes.save(new CourseOutcome(course, text, index[0]));
            if (type.equals("requirement")) requirements.save(new CourseRequirement(course, text, index[0]));
            if (type.equals("prerequisite")) prerequisites.save(new CoursePrerequisite(course, text, index[0]));
            index[0]++;
        });
    }
    private String uniqueSlug(String title, UUID existingPublicId) {
        String base = slugify(title);
        String slug = base;
        int suffix = 2;
        while (existingPublicId == null ? courses.existsBySlug(slug) : courses.existsBySlugAndPublicIdNot(slug, existingPublicId)) slug = base + "-" + suffix++;
        return slug;
    }
    private String slugify(String value) {
        String normalized = Normalizer.normalize(value == null ? "course" : value, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String slug = normalized.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return slug.isBlank() ? "course" : slug;
    }
    private String clean(String value) { return value == null ? null : value.trim(); }
}
