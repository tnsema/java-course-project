package com.thosem.abiijava.entity.quiz;

import com.thosem.abiijava.enums.quiz.QuestionType;
import jakarta.persistence.*;

@Entity
@Table(name = "quiz_questions")
public class QuizQuestion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "quiz_id", nullable = false) private Quiz quiz;
    @Column(name = "question_text", nullable = false, length = 2000) private String questionText;
    @Enumerated(EnumType.STRING) @Column(name = "question_type", nullable = false, length = 40) private QuestionType questionType;
    @Column(nullable = false) private int points = 1;
    @Column(name = "sort_order", nullable = false) private int sortOrder;
    protected QuizQuestion() {}
}
