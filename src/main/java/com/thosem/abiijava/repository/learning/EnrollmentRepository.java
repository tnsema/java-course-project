package com.thosem.abiijava.repository.learning;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.learning.Enrollment;
import com.thosem.abiijava.enums.learning.EnrollmentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    @EntityGraph(attributePaths = {"course", "course.owner"})
    Optional<Enrollment> findByStudentAndCourse(User student, Course course);
    boolean existsByStudentAndCourseAndStatus(User student, Course course, EnrollmentStatus status);
    boolean existsByStudentAndCourse(User student, Course course);
    long countByStudent(User student);
    long countByStudentId(Long studentId);
    long countByStudentAndStatus(User student, EnrollmentStatus status);
    long countByStudentIdAndStatus(Long studentId, EnrollmentStatus status);
    long countByStatus(EnrollmentStatus status);
    long countByCourse(Course course);
    long countByCourseOwner(User owner);
    long countByCourseOwnerId(Long ownerId);
    long countByCourseOwnerAndStatus(User owner, EnrollmentStatus status);
    long countByCourseOwnerIdAndStatus(Long ownerId, EnrollmentStatus status);
    @EntityGraph(attributePaths = {"course", "course.owner"})
    List<Enrollment> findByStudentOrderByEnrolledAtDesc(User student);
    @EntityGraph(attributePaths = {"course", "course.owner"})
    List<Enrollment> findByStudentIdOrderByEnrolledAtDesc(Long studentId);
    @EntityGraph(attributePaths = {"student"})
    List<Enrollment> findByCourseOrderByEnrolledAtDesc(Course course);
}
