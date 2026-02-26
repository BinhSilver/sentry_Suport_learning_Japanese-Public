package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Response chứa danh sách kanji candidates.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HandwritingRecognitionResponse {

    private List<HandwritingCandidateDTO> candidates = new ArrayList<>();
    private String error;
}

