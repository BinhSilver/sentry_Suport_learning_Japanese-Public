package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestionResultResponse {
    private String questionText;
    private String userAnswer;
    private String correctAnswer;
    private Boolean isCorrect;
}

