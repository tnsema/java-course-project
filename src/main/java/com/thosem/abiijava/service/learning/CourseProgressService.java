package com.thosem.abiijava.service.learning;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.Lesson;
import com.thosem.abiijava.entity.learning.CourseProgress;
import com.thosem.abiijava.enums.learning.LessonProgressStatus;
import com.thosem.abiijava.repository.course.LessonRepository;
import com.thosem.abiijava.repository.learning.CourseProgressRepository;
import com.thosem.abiijava.repository.learning.LessonProgressRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CourseProgressService {
    private final CourseProgressRepository courseProgress;
    private final LessonProgressRepository lessonProgress;
    private final LessonRepository lessons;
    public CourseProgressService(CourseProgressRepository courseProgress, LessonProgressRepository lessonProgress, LessonRepository lessons) {
        this.courseProgress = courseProgress; this.lessonProgress = lessonProgress; this.lessons = lessons;
    }
    @Transactional
    public CourseProgress recalculate(User student, Course course, Lesson lastLesson) {
        CourseProgress progress = courseProgress.findByStudentAndCourse(student, course).orElseGet(() -> new CourseProgress(student, course));
        int total = (int) lessons.countByCourse(course);
        int completed = (int) lessonProgress.countCompletedByStudentAndCourse(student, course, LessonProgressStatus.COMPLETED);
        progress.recalculate(completed, total, lastLesson);
        return courseProgress.save(progress);
    }
}
