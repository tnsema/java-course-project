package com.thosem.abiijava.dto.course;

import com.thosem.abiijava.enums.course.LessonType;
import jakarta.validation.constraints.*;
import org.springframework.web.multipart.MultipartFile;

public class LessonRequest {
    @NotBlank @Size(max = 180)
    private String title;
    @Size(max = 1500)
    private String description;
    @NotNull
    private LessonType lessonType = LessonType.RICH_TEXT;
    @Min(0)
    private Integer estimatedDurationMinutes;
    @Size(max = 12000)
    private String contentText;
    @Size(max = 1000)
    private String externalUrl;
    @Min(0)
    private int sortOrder;
    private MultipartFile mediaFile;
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LessonType getLessonType() { return lessonType; }
    public void setLessonType(LessonType lessonType) { this.lessonType = lessonType; }
    public Integer getEstimatedDurationMinutes() { return estimatedDurationMinutes; }
    public void setEstimatedDurationMinutes(Integer estimatedDurationMinutes) { this.estimatedDurationMinutes = estimatedDurationMinutes; }
    public String getContentText() { return contentText; }
    public void setContentText(String contentText) { this.contentText = contentText; }
    public String getExternalUrl() { return externalUrl; }
    public void setExternalUrl(String externalUrl) { this.externalUrl = externalUrl; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public MultipartFile getMediaFile() { return mediaFile; }
    public void setMediaFile(MultipartFile mediaFile) { this.mediaFile = mediaFile; }
}
