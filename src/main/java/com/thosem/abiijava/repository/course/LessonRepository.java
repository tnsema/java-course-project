package com.thosem.abiijava.repository.course;

import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.CourseModule;
import com.thosem.abiijava.entity.course.Lesson;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface LessonRepository extends JpaRepository<Lesson, Long> {
    @EntityGraph(attributePaths = {"module", "module.course", "module.course.owner"})
    Optional<Lesson> findByPublicId(UUID publicId);
    List<Lesson> findByModuleOrderBySortOrderAsc(CourseModule module);
    long countByModule(CourseModule module);
    @Query("select count(l) from Lesson l where l.module.course = :course")
    long countByCourse(@Param("course") Course course);
    @Query("select l from Lesson l join fetch l.module m where m.course = :course order by m.sortOrder asc, l.sortOrder asc")
    List<Lesson> findByCourseOrdered(@Param("course") Course course);
}
