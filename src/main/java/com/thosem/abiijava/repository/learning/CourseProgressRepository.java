package com.thosem.abiijava.repository.learning;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.learning.CourseProgress;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CourseProgressRepository extends JpaRepository<CourseProgress, Long> {
    Optional<CourseProgress> findByStudentAndCourse(User student, Course course);
    long countByStudent(User student);
}
