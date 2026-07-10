package com.thosem.abiijava.entity.course;

import jakarta.persistence.*;

@Entity
@Table(name = "course_requirements")
public class CourseRequirement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "course_id", nullable = false)
    private Course course;
    @Column(nullable = false, length = 500)
    private String text;
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
    protected CourseRequirement() {}
    public CourseRequirement(Course course, String text, int sortOrder) { this.course = course; this.text = text; this.sortOrder = sortOrder; }
    public Course getCourse() { return course; }
    public String getText() { return text; }
    public int getSortOrder() { return sortOrder; }
}
