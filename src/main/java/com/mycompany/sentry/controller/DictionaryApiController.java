package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.DictionarySearchResponse;
import com.mycompany.sentry.dto.WordDTO;
import com.mycompany.sentry.service.JishoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/dictionary")
@CrossOrigin(origins = "*")
public class DictionaryApiController {

    private static final Logger log = LoggerFactory.getLogger(DictionaryApiController.class);

    @Autowired
    private JishoService jishoService;

    @org.springframework.beans.factory.annotation.Value("${dictionary.search.max-query-length:200}")
    private int maxQueryLength;

    @GetMapping("/search")
    public ResponseEntity<DictionarySearchResponse> search(
            @RequestParam("q") String query,
            @RequestParam(value = "jlpt", required = false) String jlptLevel,
            @RequestParam(value = "limit", required = false) Integer limit,
            @RequestParam(value = "details", defaultValue = "false") boolean includeDetails) {

        if (query == null || query.trim().isEmpty() || "?".equals(query.trim())) {
            return ResponseEntity.ok(new DictionarySearchResponse(
                query != null ? query : "", List.of(), 0, "empty"
            ));
        }

        String normalizedQuery = query.trim();
        
        if (normalizedQuery.contains("%")) {
            try {
                normalizedQuery = URLDecoder.decode(normalizedQuery, StandardCharsets.UTF_8);
            } catch (Exception e) {
                // Ignore
            }
        }
        
        if (normalizedQuery.length() > maxQueryLength) {
            return ResponseEntity.badRequest().body(
                new DictionarySearchResponse(
                    normalizedQuery.substring(0, maxQueryLength) + "...", 
                    List.of(), 
                    0, 
                    "error"
                )
            );
        }

        Integer effectiveLimit = sanitizeLimit(limit);

        try {
            List<WordDTO> words;

            if (jlptLevel != null && !jlptLevel.trim().isEmpty()) {
                words = jishoService.searchWordsWithJlpt(normalizedQuery, jlptLevel, includeDetails);
            } else {
                words = jishoService.searchWords(normalizedQuery, includeDetails);
            }

            if (effectiveLimit != null && effectiveLimit > 0 && words.size() > effectiveLimit) {
                words = words.subList(0, effectiveLimit);
            }

            String searchType = detectSearchType(normalizedQuery);

            return ResponseEntity.ok(new DictionarySearchResponse(
                normalizedQuery, words, words.size(), searchType
            ));

        } catch (Exception e) {
            log.error("Lỗi khi tìm kiếm từ vựng cho query '{}': {}", normalizedQuery, e.getMessage(), e);
            return ResponseEntity.internalServerError().body(
                new DictionarySearchResponse(normalizedQuery, List.of(), 0, "error")
            );
        }
    }

    @PostMapping("/clear-cache")
    public ResponseEntity<java.util.Map<String, String>> clearCache(
            @RequestParam(value = "q", required = false) String query) {
        java.util.Map<String, String> response = new java.util.HashMap<>();
        if (query != null && !query.trim().isEmpty()) {
            jishoService.clearCache(query);
            response.put("message", "Cache cleared for: " + query);
        } else {
            jishoService.clearAllCache();
            response.put("message", "All cache cleared");
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/word-detail")
    public ResponseEntity<WordDTO> getWordDetail(
            @RequestParam("q") String query,
            @RequestParam(value = "word", required = false) String word,
            @RequestParam(value = "reading", required = false) String reading) {

        if (query == null || query.trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        String normalizedQuery = query.trim();
        try {
            List<WordDTO> words = jishoService.searchWords(normalizedQuery, true);
            WordDTO target = findMatchingWord(words, word, reading);
            if (target == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(target);
        } catch (Exception ex) {
            log.error("Lỗi khi lấy word detail cho '{}': {}", normalizedQuery, ex.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Phát hiện loại tìm kiếm dựa trên ký tự trong query
     * 
     * @param query Query string
     * @return Loại tìm kiếm: "kanji", "hiragana", "katakana", "romaji", "mixed", hoặc "unknown"
     */
    private String detectSearchType(String query) {
        if (query == null || query.isEmpty()) return "unknown";
        if (query.matches(".*[\\u4E00-\\u9FAF].*")) return "kanji";
        if (query.matches(".*[\\u3040-\\u309F].*")) return "hiragana";
        if (query.matches(".*[\\u30A0-\\u30FF].*")) return "katakana";
        if (query.matches("^[a-zA-Z\\s-]+$")) return "romaji";
        return "mixed";
    }

    /**
     * Sanitize limit parameter: đảm bảo limit hợp lệ và không vượt quá 50
     * 
     * @param limit Limit từ request parameter
     * @return Limit đã được sanitize hoặc null nếu không hợp lệ
     */
    private Integer sanitizeLimit(Integer limit) {
        if (limit == null || limit <= 0) {
            return null;
        }
        return Math.min(limit, 50);
    }

    /**
     * Tìm WordDTO khớp với word và/hoặc reading từ danh sách
     * Ưu tiên match chính xác cả word và reading để tránh nhầm lẫn giữa các từ đồng âm
     * 
     * @param words Danh sách WordDTO
     * @param word Word cần tìm (optional)
     * @param reading Reading cần tìm (optional)
     * @return WordDTO khớp đầu tiên, hoặc từ đầu tiên nếu không có word/reading, hoặc null nếu danh sách rỗng
     */
    private WordDTO findMatchingWord(List<WordDTO> words, String word, String reading) {
        if (words == null || words.isEmpty()) {
            return null;
        }
        if ((word == null || word.isBlank()) && (reading == null || reading.isBlank())) {
            return words.get(0);
        }
        
        // Ưu tiên 1: Tìm từ vựng khớp CẢ word VÀ reading (nếu cả hai đều có)
        // Điều này đảm bảo phân biệt được các từ đồng âm như "橋" (はし) và "箸" (はし)
        if (word != null && !word.isBlank() && reading != null && !reading.isBlank()) {
            for (WordDTO dto : words) {
                if (word.equals(dto.getWord()) && reading.equals(dto.getReading())) {
                    return dto;
                }
            }
        }
        
        // Ưu tiên 2: Nếu không tìm thấy match cả hai, tìm match theo word
        if (word != null && !word.isBlank()) {
            for (WordDTO dto : words) {
                if (word.equals(dto.getWord())) {
                    return dto;
                }
            }
        }
        
        // Ưu tiên 3: Cuối cùng mới match theo reading (có thể trả về từ sai nếu có nhiều từ cùng reading)
        if (reading != null && !reading.isBlank()) {
            for (WordDTO dto : words) {
                if (reading.equals(dto.getReading())) {
                    return dto;
                }
            }
        }
        
        // Fallback: trả về từ đầu tiên nếu không match được gì
        return words.get(0);
    }
}