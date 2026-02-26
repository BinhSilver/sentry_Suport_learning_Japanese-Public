package com.mycompany.sentry.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnswerDTO {
    private Integer answerId;  // nullable - có giá trị khi update, null khi tạo mới
    
    @NotBlank(message = "Answer text is required")
    @Size(max = 500, message = "Answer text must be at most 500 characters")
    private String text;
    
    @NotNull(message = "isCorrect field is required")
    private Boolean isCorrect;
    
    private Integer answerNumber;
}

