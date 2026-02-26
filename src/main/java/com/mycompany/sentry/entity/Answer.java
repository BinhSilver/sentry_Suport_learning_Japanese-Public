package com.mycompany.sentry.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "Answers")
@Data
public class Answer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "AnswerID")
    private Integer answerID;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "QuestionID")
    private Question question;

    @Column(name = "AnswerText", columnDefinition = "TEXT")
    private String answerText;

    @Column(name = "IsCorrect")
    private Boolean isCorrect;

    @Column(name = "AnswerNumber")
    private Integer answerNumber;
}


