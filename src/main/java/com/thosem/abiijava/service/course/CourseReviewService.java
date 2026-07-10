package com.thosem.abiijava.service.course;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.CourseReview;
import com.thosem.abiijava.enums.course.CourseReviewDecision;
import com.thosem.abiijava.enums.course.CourseStatus;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.InvalidCourseStateException;
import com.thosem.abiijava.repository.course.CourseRepository;
import com.thosem.abiijava.repository.course.CourseReviewRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CourseReviewService {
    private final CourseRepository courses;
    private final CourseReviewRepository reviews;
    private final CourseService courseService;
    public CourseReviewService(CourseRepository courses, CourseReviewRepository reviews, CourseService courseService) { this.courses = courses; this.reviews = reviews; this.courseService = courseService; }
    @Transactional
    public void approve(User reviewer, UUID publicId) {
        Course course = courseService.byPublicId(publicId);
        requireReviewer(reviewer, course);
        requirePending(course);
        course.approve(reviewer);
        courses.save(course);
        reviews.save(new CourseReview(course, reviewer, CourseReviewDecision.APPROVED, "Approved and published."));
    }
    @Transactional
    public void reject(User reviewer, UUID publicId, String notes) {
        Course course = courseService.byPublicId(publicId);
        requireReviewer(reviewer, course);
        requirePending(course);
        if (notes == null || notes.isBlank()) throw new BadRequestException("Review notes are required when rejecting a course.");
        course.reject(reviewer, notes.trim());
        courses.save(course);
        reviews.save(new CourseReview(course, reviewer, CourseReviewDecision.REJECTED, notes.trim()));
    }
    @Transactional
    public void requestChanges(User reviewer, UUID publicId, String notes) {
        Course course = courseService.byPublicId(publicId);
        requireReviewer(reviewer, course);
        requirePending(course);
        if (notes == null || notes.isBlank()) throw new BadRequestException("Correction notes are required when requesting changes.");
        course.requestChanges(reviewer, notes.trim());
        courses.save(course);
        reviews.save(new CourseReview(course, reviewer, CourseReviewDecision.CHANGES_REQUESTED, notes.trim()));
    }
    private void requireReviewer(User reviewer, Course course) {
        boolean root = courseService.hasRole(reviewer, "ROOT");
        boolean admin = courseService.hasRole(reviewer, "ADMIN");
        if (!root && !admin) throw new AccessDeniedException("Only ROOT and ADMIN can review courses.");
        if (admin && !root && course.getOwner().getId().equals(reviewer.getId())) throw new AccessDeniedException("Admins cannot review their own course.");
    }
    private void requirePending(Course course) {
        if (course.getStatus() != CourseStatus.PENDING_REVIEW) throw new InvalidCourseStateException("Only pending courses can be reviewed.");
    }
}
