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
public class QuestionDTO {
    private Integer questionId;  // nullable - có giá trị khi update, null khi tạo mới
    
    @NotBlank(message = "Question text is required")
    @Size(max = AppConstants.MAX_QUESTION_TEXT_LENGTH, message = "Question text must be at most 1000 characters")
    private String questionText;
    
    // timeLimit có thể null, nếu có giá trị thì phải >= 1
    private Integer timeLimit;
    
    @NotNull(message = "Answers list is required")
    @Size(min = AppConstants.MIN_ANSWERS_PER_QUESTION, message = "Each question must have at least 2 answers")
    @Valid
    private List<AnswerDTO> answers;
}

