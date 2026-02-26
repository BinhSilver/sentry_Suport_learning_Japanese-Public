package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuestionResponse {
    private Integer questionId;
    private String questionText;
    private Integer timeLimit;
    private List<AnswerResponse> answers;
}

