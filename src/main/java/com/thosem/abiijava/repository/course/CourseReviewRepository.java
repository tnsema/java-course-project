package com.thosem.abiijava.repository.course;

import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.CourseReview;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseReviewRepository extends JpaRepository<CourseReview, Long> {
    @EntityGraph(attributePaths = "reviewer")
    List<CourseReview> findByCourseOrderByCreatedAtDesc(Course course);
}
