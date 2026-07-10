package com.thosem.abiijava.repository.course;

import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.CourseModule;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseModuleRepository extends JpaRepository<CourseModule, Long> {
    @EntityGraph(attributePaths = {"course", "course.owner"})
    Optional<CourseModule> findByPublicId(UUID publicId);
    List<CourseModule> findByCourseOrderBySortOrderAsc(Course course);
    long countByCourse(Course course);
}
