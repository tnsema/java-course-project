package com.thosem.abiijava.repository.course;

import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.CourseRequirement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseRequirementRepository extends JpaRepository<CourseRequirement, Long> {
    List<CourseRequirement> findByCourseOrderBySortOrderAsc(Course course);
    void deleteByCourse(Course course);
}
