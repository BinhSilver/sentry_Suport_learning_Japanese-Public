package com.mycompany.sentry.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class VocabularyForm {
    @NotBlank(message = "Word is required")
    private String word;
    
    private String meaning;
    
    private String reading;
    
    private String example;
    
    private String imagePath;
}

