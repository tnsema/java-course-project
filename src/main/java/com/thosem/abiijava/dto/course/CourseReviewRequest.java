package com.thosem.abiijava.dto.course;

import jakarta.validation.constraints.Size;

public class CourseReviewRequest {
    @Size(max = 4000)
    private String reviewNotes;
    public String getReviewNotes() { return reviewNotes; }
    public void setReviewNotes(String reviewNotes) { this.reviewNotes = reviewNotes; }
}
