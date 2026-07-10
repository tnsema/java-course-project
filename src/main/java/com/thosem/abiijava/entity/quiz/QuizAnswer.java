package com.thosem.abiijava.entity.quiz;

import jakarta.persistence.*;

@Entity
@Table(name = "quiz_answers")
public class QuizAnswer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "question_id", nullable = false) private QuizQuestion question;
    @Column(name = "answer_text", nullable = false, length = 1000) private String answerText;
    @Column(name = "is_correct", nullable = false) private boolean correct;
    @Column(name = "sort_order", nullable = false) private int sortOrder;
    protected QuizAnswer() {}
}
