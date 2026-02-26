package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * DTO cho từ vựng đã được transform từ Jisho API
 * Dễ sử dụng cho frontend
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WordDTO {
    private String word;
    private String reading;
    private List<String> meanings; // Nghĩa tiếng Anh
    private List<String> vietnameseMeanings; // Nghĩa tiếng Việt
    private List<String> partsOfSpeech;
    private List<String> tags;
    private List<String> jlpt;
    private Boolean isCommon;
    private List<ExampleDTO> examples;
    private List<KanjiInfo> kanjiInfo; // Thông tin kanji trong từ (on-yomi, kun-yomi, meanings)
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExampleDTO {
        private String japanese;
        private String english;
    }
    
    /**
     * Thông tin về một kanji trong từ
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KanjiInfo {
        private String character;      // Ký tự kanji
        private List<String> onyomi;   // Âm on (音読み)
        private List<String> kunyomi;  // Âm kun (訓読み)
        private List<String> meanings; // Nghĩa của kanji
    }
}

