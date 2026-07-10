package com.thosem.abiijava.repository.course;

import com.thosem.abiijava.entity.course.Lesson;
import com.thosem.abiijava.entity.course.LessonAttachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LessonAttachmentRepository extends JpaRepository<LessonAttachment, Long> {
    List<LessonAttachment> findByLessonOrderBySortOrderAsc(Lesson lesson);
}
