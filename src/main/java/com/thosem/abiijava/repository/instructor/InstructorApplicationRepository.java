package com.thosem.abiijava.repository.instructor;

import com.thosem.abiijava.entity.instructor.InstructorApplication;
import com.thosem.abiijava.enums.instructor.InstructorApplicationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InstructorApplicationRepository extends JpaRepository<InstructorApplication, Long> {
    Optional<InstructorApplication> findByPublicId(UUID publicId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InstructorApplication> findWithLockByPublicId(UUID publicId);

    boolean existsByEmailAndStatusIn(String email, Collection<InstructorApplicationStatus> statuses);

    long countByStatusIn(Collection<InstructorApplicationStatus> statuses);

    List<InstructorApplication> findAllByOrderByCreatedAtDesc();
}
