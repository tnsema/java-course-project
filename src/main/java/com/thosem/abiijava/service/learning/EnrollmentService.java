package com.thosem.abiijava.service.learning;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.learning.Enrollment;
import com.thosem.abiijava.enums.learning.EnrollmentStatus;
import com.thosem.abiijava.repository.learning.EnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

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
    public boolean hasEnrollment(User student, Course course) {
        return enrollments.existsByStudentAndCourse(student, course);
    }
    public Optional<Enrollment> find(User student, Course course) {
        return enrollments.findByStudentAndCourse(student, course);
    }
    public List<Enrollment> byStudent(User student) {
        return enrollments.findByStudentOrderByEnrolledAtDesc(student);
    }
    public List<Enrollment> byCourse(Course course) {
        return enrollments.findByCourseOrderByEnrolledAtDesc(course);
    }
    @Transactional
    public Enrollment activate(User student, Course course) {
        Enrollment enrollment = enroll(student, course);
        if (enrollment.getStatus() != EnrollmentStatus.ACTIVE) {
            enrollment.activate();
        }
        return enrollment;
    }
}
