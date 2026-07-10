package com.thosem.abiijava.entity.course;

import jakarta.persistence.*;

@Entity
@Table(name = "module_outcomes")
public class ModuleOutcome {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "module_id", nullable = false)
    private CourseModule module;
    @Column(nullable = false, length = 500)
    private String text;
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;
    protected ModuleOutcome() {}
    public ModuleOutcome(CourseModule module, String text, int sortOrder) { this.module = module; this.text = text; this.sortOrder = sortOrder; }
}
