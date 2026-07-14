package com.thosem.abiijava.repository.exam;

import com.thosem.abiijava.entity.exam.Exam;
import com.thosem.abiijava.entity.auth.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ExamRepository extends JpaRepository<Exam, Long> {
    Optional<Exam> findByPublicId(UUID publicId);
    long countByCourseOwner(User owner);
}
