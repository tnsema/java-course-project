package com.thosem.abiijava.repository.learning;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.Lesson;
import com.thosem.abiijava.entity.learning.LessonProgress;
import com.thosem.abiijava.enums.learning.LessonProgressStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface LessonProgressRepository extends JpaRepository<LessonProgress, Long> {
    Optional<LessonProgress> findByStudentAndLesson(User student, Lesson lesson);
    @Query("select count(lp) from LessonProgress lp where lp.student = :student and lp.lesson.module.course = :course and lp.status = :status")
    long countCompletedByStudentAndCourse(@Param("student") User student, @Param("course") Course course, @Param("status") LessonProgressStatus status);
}
