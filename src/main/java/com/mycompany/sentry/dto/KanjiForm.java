package com.mycompany.sentry.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class KanjiForm {
    @NotBlank(message = "Character is required")
    private String character;
    
    private String onyomi;
    
    private String kunyomi;
    
    private String meaning;
}

