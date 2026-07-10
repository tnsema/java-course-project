package com.thosem.abiijava.service.learning;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.Lesson;
import com.thosem.abiijava.entity.learning.LessonProgress;
import com.thosem.abiijava.repository.learning.LessonProgressRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LessonProgressService {
    private final LessonProgressRepository progress;
    private final CourseProgressService courseProgress;
    public LessonProgressService(LessonProgressRepository progress, CourseProgressService courseProgress) { this.progress = progress; this.courseProgress = courseProgress; }
    @Transactional
    public void complete(User student, Lesson lesson) {
        LessonProgress lessonProgress = progress.findByStudentAndLesson(student, lesson).orElseGet(() -> new LessonProgress(student, lesson));
        lessonProgress.complete();
        progress.save(lessonProgress);
        Course course = lesson.getModule().getCourse();
        courseProgress.recalculate(student, course, lesson);
    }
}
