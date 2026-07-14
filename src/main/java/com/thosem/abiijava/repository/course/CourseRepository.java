package com.thosem.abiijava.repository.course;

import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.enums.course.CourseStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CourseRepository extends JpaRepository<Course, Long> {
    @EntityGraph(attributePaths = "owner")
    Optional<Course> findByPublicId(UUID publicId);
    Optional<Course> findBySlug(String slug);
    boolean existsBySlug(String slug);
    boolean existsBySlugAndPublicIdNot(String slug, UUID publicId);
    List<Course> findByOwnerOrderByCreatedAtDesc(User owner);
    List<Course> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    long countByOwner(User owner);
    long countByOwnerId(Long ownerId);
    long countByOwnerAndStatus(User owner, CourseStatus status);
    long countByOwnerIdAndStatus(Long ownerId, CourseStatus status);
    @EntityGraph(attributePaths = "owner")
    List<Course> findByStatusOrderByCreatedAtDesc(CourseStatus status);
    long countByStatus(CourseStatus status);
    @EntityGraph(attributePaths = "owner")
    List<Course> findByStatusNotOrderByCreatedAtDesc(CourseStatus status);
    List<Course> findAllByOrderByCreatedAtDesc();
}
