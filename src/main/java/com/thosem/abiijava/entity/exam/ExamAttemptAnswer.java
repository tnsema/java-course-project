package com.thosem.abiijava.entity.exam;

import jakarta.persistence.*;

@Entity
@Table(name = "exam_attempt_answers")
public class ExamAttemptAnswer {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "attempt_id", nullable = false) private ExamAttempt attempt;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "question_id", nullable = false) private ExamQuestion question;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "selected_answer_id") private ExamAnswer selectedAnswer;
    @Column(name = "is_correct", nullable = false) private boolean correct;
    @Column(name = "points_awarded", nullable = false) private int pointsAwarded;
    protected ExamAttemptAnswer() {}
}
