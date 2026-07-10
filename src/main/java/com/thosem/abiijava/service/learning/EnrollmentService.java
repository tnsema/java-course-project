package com.thosem.abiijava.service.learning;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.learning.Enrollment;
import com.thosem.abiijava.enums.learning.EnrollmentStatus;
import com.thosem.abiijava.repository.learning.EnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnrollmentService {
    private final EnrollmentRepository enrollments;
    public EnrollmentService(EnrollmentRepository enrollments) { this.enrollments = enrollments; }
    @Transactional
    public Enrollment enroll(User student, Course course) {
        return enrollments.findByStudentAndCourse(student, course)
                .orElseGet(() -> enrollments.save(new Enrollment(student, course, course.getPrice().signum() == 0 ? EnrollmentStatus.ACTIVE : EnrollmentStatus.PENDING_PAYMENT)));
    }
    public boolean hasActiveEnrollment(User student, Course course) {
        return enrollments.existsByStudentAndCourseAndStatus(student, course, EnrollmentStatus.ACTIVE);
    }
}
