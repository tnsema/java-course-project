package com.thosem.abiijava.dto.instructor;

import com.thosem.abiijava.entity.instructor.InstructorApplication;
import com.thosem.abiijava.enums.instructor.InstructorApplicationStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record InstructorApplicationResponse(
        UUID publicId, String firstName, String middleName, String lastName,
        String email, String phone, String bio, String expertise, String motivation,
        InstructorApplicationStatus status, String reviewNotes, String reviewedByEmail,
        LocalDateTime reviewedAt, LocalDateTime createdAt
) {
    public static InstructorApplicationResponse from(InstructorApplication application) {
        return new InstructorApplicationResponse(
                application.getPublicId(), application.getFirstName(), application.getMiddleName(),
                application.getLastName(), application.getEmail(), application.getPhone(),
                application.getBio(), application.getExpertise(), application.getMotivation(),
                application.getStatus(), application.getReviewNotes(),
                application.getReviewedBy() == null ? null : application.getReviewedBy().getEmail(),
                application.getReviewedAt(), application.getCreatedAt()
        );
    }
}
