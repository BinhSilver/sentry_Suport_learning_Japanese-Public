package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuizResultResponse {
    private Integer quizId;
    private String quizTitle;
    private Integer totalQuestions;
    private Integer correctAnswers;
    private Double score; // Điểm số (phần trăm)
    private Boolean isPassed; // Đạt yêu cầu (>= 70%) hay chưa
    private List<QuestionResultResponse> questions;
}

