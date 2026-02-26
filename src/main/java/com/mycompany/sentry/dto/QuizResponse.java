package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuizResponse {
    private Integer quizId;
    private String title;
    private Integer lessonId;
    private List<QuestionResponse> questions;
}

