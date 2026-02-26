package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response cho tìm kiếm từ vựng
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DictionarySearchResponse {
    private String query;
    private List<WordDTO> words;
    private Integer totalResults;
    private String searchType; // kanji, hiragana, romaji, english
}

