package com.mycompany.sentry.dto;

import com.mycompany.sentry.constant.AppConstants;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateQuizRequest {
    @NotNull(message = "Lesson ID is required")
    private Integer lessonId;
    
    @NotBlank(message = "Quiz title is required")
    @Size(max = 255, message = "Quiz title must be at most 255 characters")
    private String title;
    
    @NotNull(message = "Questions list is required")
    @Size(min = AppConstants.MIN_QUESTIONS_PER_QUIZ, message = "Quiz must have at least 1 question")
    @Valid
    private List<QuestionDTO> questions;
}

