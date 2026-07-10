package com.thosem.abiijava.dto.course;

import jakarta.validation.constraints.*;

public class ModuleRequest {
    @NotBlank @Size(max = 180)
    private String title;
    @Size(max = 1500)
    private String description;
    @Size(max = 2000)
    private String finalOverview;
    private boolean freePreview;
    @Min(0)
    private int sortOrder;
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getFinalOverview() { return finalOverview; }
    public void setFinalOverview(String finalOverview) { this.finalOverview = finalOverview; }
    public boolean isFreePreview() { return freePreview; }
    public void setFreePreview(boolean freePreview) { this.freePreview = freePreview; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
