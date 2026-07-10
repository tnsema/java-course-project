package com.thosem.abiijava.entity.quiz;

import jakarta.persistence.*;

@Entity
@Table(name = "quiz_attempt_answers")
public class QuizAttemptAnswer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "attempt_id", nullable = false) private QuizAttempt attempt;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "question_id", nullable = false) private QuizQuestion question;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "selected_answer_id") private QuizAnswer selectedAnswer;
    @Column(name = "is_correct", nullable = false) private boolean correct;
    @Column(name = "points_awarded", nullable = false) private int pointsAwarded;
    protected QuizAttemptAnswer() {}
}
