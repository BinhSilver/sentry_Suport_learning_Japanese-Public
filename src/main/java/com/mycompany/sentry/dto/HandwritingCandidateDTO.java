package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Một kanji candidate từ kết quả nhận dạng.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HandwritingCandidateDTO {

    private String character;
    
    private Double score;
    
    private Integer strokeCount;
}

