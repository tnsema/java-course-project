package com.thosem.abiijava.repository.course;

import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.CourseOutcome;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourseOutcomeRepository extends JpaRepository<CourseOutcome, Long> {
    List<CourseOutcome> findByCourseOrderBySortOrderAsc(Course course);
    void deleteByCourse(Course course);
}
