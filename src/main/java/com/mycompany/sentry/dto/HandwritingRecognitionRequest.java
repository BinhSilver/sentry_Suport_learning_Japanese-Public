package com.mycompany.sentry.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Payload gửi từ frontend chứa thông tin nét vẽ.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HandwritingRecognitionRequest {

    @Positive
    private Double width;

    @Positive
    private Double height;

    @NotEmpty
    @Valid
    private List<HandwritingStroke> strokes = new ArrayList<>();
    
    private Boolean fuzzy = false;
    
    private Boolean offby1 = false;
    
    private Integer maxResults = 20;
}

