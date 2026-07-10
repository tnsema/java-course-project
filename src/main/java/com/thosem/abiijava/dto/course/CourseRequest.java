package com.thosem.abiijava.dto.course;

import com.thosem.abiijava.enums.course.CourseLevel;
import jakarta.validation.constraints.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class CourseRequest {
    @NotBlank @Size(max = 180)
    private String title;
    @NotBlank @Size(max = 400)
    private String shortDescription;
    @Size(max = 12000)
    private String description;
    @NotNull
    private CourseLevel level = CourseLevel.BEGINNER;
    @NotNull @DecimalMin("0.00")
    private BigDecimal price = BigDecimal.ZERO;
    @NotBlank @Size(min = 3, max = 3)
    private String currencyCode = "ZAR";
    private MultipartFile courseImage;
    private List<String> outcomes = new ArrayList<>();
    private List<String> requirements = new ArrayList<>();
    private List<String> prerequisites = new ArrayList<>();

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getShortDescription() { return shortDescription; }
    public void setShortDescription(String shortDescription) { this.shortDescription = shortDescription; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public CourseLevel getLevel() { return level; }
    public void setLevel(CourseLevel level) { this.level = level; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public String getCurrencyCode() { return currencyCode; }
    public void setCurrencyCode(String currencyCode) { this.currencyCode = currencyCode; }
    public MultipartFile getCourseImage() { return courseImage; }
    public void setCourseImage(MultipartFile courseImage) { this.courseImage = courseImage; }
    public List<String> getOutcomes() { return outcomes; }
    public void setOutcomes(List<String> outcomes) { this.outcomes = outcomes; }
    public List<String> getRequirements() { return requirements; }
    public void setRequirements(List<String> requirements) { this.requirements = requirements; }
    public List<String> getPrerequisites() { return prerequisites; }
    public void setPrerequisites(List<String> prerequisites) { this.prerequisites = prerequisites; }
}
