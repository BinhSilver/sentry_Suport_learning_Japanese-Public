package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO cho chi tiết Kanji
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class KanjiDetailDTO {
    private String character;
    private List<String> kunyomi;
    private List<String> onyomi;
    private List<String> meanings;
    private Integer strokeCount;
    private String radical;
    private List<String> components;
    private List<WordDTO> vocabulary;
    private List<String> strokes;
}

