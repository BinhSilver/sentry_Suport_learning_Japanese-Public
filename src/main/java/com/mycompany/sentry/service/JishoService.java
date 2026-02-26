package com.mycompany.sentry.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mycompany.sentry.dto.WordDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.RequestEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Service tích hợp với Jisho.org API để tìm kiếm từ vựng tiếng Nhật
 * API endpoint: https://jisho.org/api/v1/search/words?keyword={query}
 */
@Service
public class JishoService {

    private static final Logger log = LoggerFactory.getLogger(JishoService.class);
    private static final String JISHO_API_BASE = "https://jisho.org/api/v1/search/words";
    private static final String KANJI_API_URL = "https://kanjiapi.dev/v1/kanji/";
    private static final String JLPT_PREFIX = "jlpt-";
    private static final int KANJI_UNICODE_START = 0x4E00;
    private static final int KANJI_UNICODE_END = 0x9FAF;
    private static final int MAX_KANJI_PER_WORD = 5;
    
    private final RestTemplate restTemplate;
    private final TranslationService translationService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Map<String, List<WordDTO>> cache = new ConcurrentHashMap<>();
    private final Map<String, Long> cacheTimestamps = new ConcurrentHashMap<>();
    private final Map<String, WordDTO.KanjiInfo> kanjiInfoCache = new ConcurrentHashMap<>();
    private final Map<String, Long> negativeCache = new ConcurrentHashMap<>();
    private static final long CACHE_TTL = 3600000; // 1 giờ (3600 giây)
    private static final long NEGATIVE_CACHE_TTL = 30000; // 30 giây
    
    // Configuration từ application.properties
    private final int maxResults;
    private final boolean translationEnabled;
    private final boolean kanjiInfoEnabled;
    private final int apiTimeout;
    private final int maxCacheEntries;
    private final int maxWordsToTranslate;

    public JishoService(
            RestTemplateBuilder builder, 
            TranslationService translationService,
            @org.springframework.beans.factory.annotation.Value("${dictionary.search.max-results:20}") int maxResults,
            @org.springframework.beans.factory.annotation.Value("${dictionary.translation.enabled:true}") boolean translationEnabled,
            @org.springframework.beans.factory.annotation.Value("${dictionary.kanji-info.enabled:true}") boolean kanjiInfoEnabled,
            @org.springframework.beans.factory.annotation.Value("${dictionary.api.timeout:5}") int apiTimeout,
            @org.springframework.beans.factory.annotation.Value("${dictionary.cache.max-entries:1000}") int maxCacheEntries,
            @org.springframework.beans.factory.annotation.Value("${dictionary.translation.max-words-to-translate:10}") int maxWordsToTranslate) {
        
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        int connectTimeout = Math.min(apiTimeout, 4);
        requestFactory.setConnectTimeout((int) Duration.ofSeconds(connectTimeout).toMillis());
        requestFactory.setReadTimeout((int) Duration.ofSeconds(apiTimeout).toMillis());

        this.restTemplate = builder
                .requestFactory(() -> requestFactory)
                .build();
        this.translationService = translationService;
        this.maxResults = maxResults;
        this.translationEnabled = translationEnabled;
        this.kanjiInfoEnabled = kanjiInfoEnabled;
        this.apiTimeout = apiTimeout;
        this.maxCacheEntries = maxCacheEntries;
        this.maxWordsToTranslate = maxWordsToTranslate;
        
        log.info("JishoService initialized: maxResults={}, translationEnabled={}, kanjiInfoEnabled={}, apiTimeout={}s, maxCacheEntries={}, maxWordsToTranslate={}", 
                maxResults, translationEnabled, kanjiInfoEnabled, apiTimeout, maxCacheEntries, maxWordsToTranslate);
    }

    /**
     * Tìm kiếm từ vựng trên Jisho.org (không include details)
     * 
     * @param query Từ khóa tìm kiếm (có thể là kanji, hiragana, katakana, romaji, hoặc tiếng Anh)
     * @return Danh sách WordDTO chứa thông tin từ vựng
     */
    public List<WordDTO> searchWords(String query) {
        return searchWords(query, false);
    }

    /**
     * Tìm kiếm từ vựng trên Jisho.org với tùy chọn include details
     * Sử dụng cache để tối ưu hiệu suất
     * 
     * @param query Từ khóa tìm kiếm (có thể là kanji, hiragana, katakana, romaji, hoặc tiếng Anh)
     *              Có thể thêm filter trực tiếp vào query như: "大統領 #sentences" hoặc "#jlpt-n5"
     * @param includeDetails Có parse đầy đủ thông tin (parts of speech, tags, kanji info) hay không
     * @return Danh sách WordDTO chứa thông tin từ vựng
     */
    public List<WordDTO> searchWords(String query, boolean includeDetails) {
        if (query == null || query.trim().isEmpty()) {
            return Collections.emptyList();
        }

        String normalizedQuery = query.trim();
        String cacheKey = buildCacheKey(normalizedQuery, includeDetails);

        if (isNegativeCacheValid(cacheKey)) {
            return Collections.emptyList();
        }

        if (isCacheValid(cacheKey)) {
            return new ArrayList<>(cache.get(cacheKey));
        }

        try {
            String encodedQuery = URLEncoder.encode(normalizedQuery, StandardCharsets.UTF_8);
            String url = JISHO_API_BASE + "?keyword=" + encodedQuery;

            RequestEntity<Void> request = RequestEntity
                    .get(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .header("Accept", "application/json")
                    .build();

            String responseBody = restTemplate.exchange(request, String.class).getBody();

            if (responseBody == null || responseBody.isBlank()) {
                log.warn("Jisho API trả về response rỗng cho query: {}", normalizedQuery);
                markNegativeCache(cacheKey);
                return Collections.emptyList();
            }

            List<WordDTO> words = parseJishoResponse(responseBody, includeDetails);

            evictOldCacheIfNeeded();
            cache.put(cacheKey, words);
            cacheTimestamps.put(cacheKey, System.currentTimeMillis());
            clearNegativeCache(cacheKey);

            return words;

        } catch (Exception ex) {
            log.error("Lỗi khi xử lý query '{}': {}", normalizedQuery, ex.getMessage(), 
                    ex instanceof JishoApiException ? "" : ex);
            markNegativeCache(cacheKey);
            return Collections.emptyList();
        }
    }

    /**
     * Tìm kiếm từ vựng với filter theo JLPT level (không include details)
     * 
     * @param query Từ khóa tìm kiếm
     * @param jlptLevel Level JLPT (ví dụ: "n5", "N5", "5", "n1", "N1", "1")
     * @return Danh sách WordDTO đã được filter theo JLPT level
     */
    public List<WordDTO> searchWordsWithJlpt(String query, String jlptLevel) {
        return searchWordsWithJlpt(query, jlptLevel, false);
    }

    /**
     * Tìm kiếm từ vựng với filter theo JLPT level
     * Filter sau khi lấy kết quả từ Jisho API
     * 
     * @param query Từ khóa tìm kiếm
     * @param jlptLevel Level JLPT (ví dụ: "n5", "N5", "5", "n1", "N1", "1")
     * @param includeDetails Có parse đầy đủ thông tin hay không
     * @return Danh sách WordDTO đã được filter theo JLPT level
     */
    public List<WordDTO> searchWordsWithJlpt(String query, String jlptLevel, boolean includeDetails) {
        if (jlptLevel == null || jlptLevel.trim().isEmpty()) {
            return searchWords(query, includeDetails);
        }

        List<WordDTO> allWords = searchWords(query, includeDetails);
        
        String targetJlpt = normalizeJlptLevel(jlptLevel);
        if (targetJlpt == null) {
            return allWords;
        }

        return allWords.stream()
                .filter(word -> word.getJlpt() != null && !word.getJlpt().isEmpty() &&
                        word.getJlpt().stream().anyMatch(jlpt -> jlpt != null && jlpt.toUpperCase().equals(targetJlpt)))
                .collect(Collectors.toList());
    }
    
    /**
     * Parse response từ Jisho API sang WordDTO
     * 
     * @param responseBody JSON response từ Jisho API
     * @param includeDetails Có parse đầy đủ thông tin (parts of speech, tags, kanji info) hay không
     * @return Danh sách WordDTO đã được parse
     * @throws JishoApiException Nếu response không hợp lệ
     */
    private List<WordDTO> parseJishoResponse(String responseBody, boolean includeDetails) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);

            JsonNode metaNode = root.path("meta").path("status");
            if (!metaNode.isInt()) {
                throw new JishoApiException("Response không chứa meta.status hợp lệ");
            }
            if (metaNode.asInt() != 200) {
                throw new JishoApiException("Jisho trả về status " + metaNode.asInt());
            }

            JsonNode dataNode = root.path("data");
            if (!dataNode.isArray()) {
                throw new JishoApiException("Response không chứa data dạng mảng");
            }
            if (dataNode.isEmpty()) {
                return Collections.emptyList();
            }

            int limit = maxResults > 0 ? Math.min(maxResults, dataNode.size()) : dataNode.size();
            List<WordDTO> words = new ArrayList<>(limit);
            
            int wordsToTranslateLimit = (includeDetails && maxWordsToTranslate > 0) ? maxWordsToTranslate : 0;

            for (int i = 0; i < limit; i++) {
                JsonNode entry = dataNode.get(i);
                try {
                    boolean shouldTranslate = includeDetails && (wordsToTranslateLimit == 0 || i < wordsToTranslateLimit);
                    WordDTO word = parseWordEntry(entry, includeDetails, shouldTranslate);
                    if (word != null) {
                        words.add(word);
                    }
                } catch (Exception ex) {
                    log.warn("Lỗi khi parse word entry tại index {}: {}", i, ex.getMessage());
                }
            }

            return words;
        } catch (JishoApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new JishoApiException("Không thể parse response từ Jisho", ex);
        }
    }

    /**
     * Parse một word entry từ Jisho API response thành WordDTO
     * 
     * Format của Jisho API (theo https://jisho.org/api/v1/search/words):
     * {
     *   "slug": "学校",
     *   "is_common": true,
     *   "tags": ["wanikani7"],
     *   "jlpt": ["jlpt-n5"],
     *   "japanese": [{"word": "学校", "reading": "がっこう"}],
     *   "senses": [{
     *     "english_definitions": ["school"],
     *     "parts_of_speech": ["Noun"],
     *     "tags": []
     *   }]
     * }
     * 
     * @param entry JsonNode chứa thông tin một từ vựng từ Jisho API
     * @param includeDetails Có parse đầy đủ thông tin hay không
     * @param shouldTranslate Có dịch nghĩa sang tiếng Việt hay không
     * @return WordDTO hoặc null nếu entry không hợp lệ
     */
    private WordDTO parseWordEntry(JsonNode entry, boolean includeDetails, boolean shouldTranslate) {
        if (entry == null || entry.isMissingNode()) {
            return null;
        }

        WordDTO word = new WordDTO();

        JsonNode japaneseNode = entry.path("japanese");
        if (japaneseNode.isArray() && japaneseNode.size() > 0) {
            JsonNode first = japaneseNode.get(0);
            word.setWord(textValue(first, "word"));
            word.setReading(textValue(first, "reading"));
        }

        if (word.getWord() == null && word.getReading() == null) {
            return null;
        }

        List<String> jlptLevels = extractJlptLevels(entry);
        List<String> topLevelTags = extractStringArray(entry.path("tags"));

        List<String> meanings = new ArrayList<>();
        List<String> partsOfSpeech = new ArrayList<>();
        List<String> senseTags = new ArrayList<>();
        
        final int MAX_MEANINGS_FOR_SEARCH = includeDetails ? Integer.MAX_VALUE : 2;

        JsonNode sensesNode = entry.path("senses");
        if (sensesNode.isArray()) {
            for (JsonNode sense : sensesNode) {
                if (sense == null || sense.isMissingNode()) continue;
                
                if (!includeDetails && meanings.size() >= MAX_MEANINGS_FOR_SEARCH) {
                    break;
                }

                JsonNode englishDefs = sense.path("english_definitions");
                if (englishDefs.isArray()) {
                    for (JsonNode def : englishDefs) {
                        if (!includeDetails && meanings.size() >= MAX_MEANINGS_FOR_SEARCH) {
                            break;
                        }
                        meanings.add(def.asText());
                    }
                }
                
                if (includeDetails) {
                    partsOfSpeech.addAll(extractStringArray(sense.path("parts_of_speech")));
                    senseTags.addAll(extractStringArray(sense.path("tags")));
                }
                extractJlptFromSenseTags(sense, jlptLevels);
            }
        }

        word.setMeanings(meanings.isEmpty() ? null : meanings);

        if (shouldTranslate && translationEnabled && !meanings.isEmpty()) {
            try {
                List<String> vietnameseMeanings = translationService.translateMeanings(meanings);
                word.setVietnameseMeanings(vietnameseMeanings.isEmpty() ? null : vietnameseMeanings);
            } catch (Exception ex) {
                log.warn("Lỗi khi dịch nghĩa, bỏ qua: {}", ex.getMessage());
            }
        }

        if (includeDetails) {
            word.setPartsOfSpeech(partsOfSpeech.isEmpty() ? null :
                    partsOfSpeech.stream().distinct().collect(Collectors.toList()));

            List<String> allTags = new ArrayList<>(topLevelTags);
            allTags.addAll(senseTags);
            word.setTags(allTags.isEmpty() ? null : allTags.stream().distinct().collect(Collectors.toList()));
        } else {
            word.setTags(topLevelTags.isEmpty() ? null : topLevelTags);
        }
        word.setJlpt(jlptLevels.isEmpty() ? null : jlptLevels);

        word.setIsCommon(entry.path("is_common").asBoolean(false));

        if (includeDetails && kanjiInfoEnabled && word.getWord() != null) {
            try {
                List<WordDTO.KanjiInfo> kanjiInfoList = extractKanjiInfo(word.getWord());
                word.setKanjiInfo(kanjiInfoList.isEmpty() ? null : kanjiInfoList);
            } catch (Exception ex) {
                log.warn("Lỗi khi lấy thông tin kanji, bỏ qua: {}", ex.getMessage());
            }
        }

        return word;
    }

    /**
     * Extract các kanji từ word và lấy thông tin chi tiết (on-yomi, kun-yomi, meanings) cho mỗi kanji
     * Giới hạn số lượng kanji để tránh quá nhiều API calls
     * 
     * @param word Từ vựng chứa kanji cần extract
     * @return Danh sách KanjiInfo, tối đa MAX_KANJI_PER_WORD phần tử
     */
    private List<WordDTO.KanjiInfo> extractKanjiInfo(String word) {
        if (word == null || word.isEmpty()) {
            return Collections.emptyList();
        }

        List<WordDTO.KanjiInfo> kanjiInfoList = new ArrayList<>();
        
        Set<String> uniqueKanji = extractKanjiCharacters(word);
        
        List<String> kanjiList = new ArrayList<>(uniqueKanji);
        if (kanjiList.size() > MAX_KANJI_PER_WORD) {
            kanjiList = kanjiList.subList(0, MAX_KANJI_PER_WORD);
        }
        for (String kanji : kanjiList) {
            WordDTO.KanjiInfo kanjiInfo = getKanjiInfo(kanji);
            if (kanjiInfo != null) {
                kanjiInfoList.add(kanjiInfo);
            }
        }

        return kanjiInfoList;
    }

    /**
     * Lấy thông tin kanji (on-yomi, kun-yomi, meanings) từ KanjiAPI
     * Sử dụng cache để tránh gọi API nhiều lần cho cùng một kanji
     * 
     * @param character Ký tự kanji cần lấy thông tin
     * @return KanjiInfo chứa thông tin kanji, hoặc empty KanjiInfo nếu lỗi
     */
    private WordDTO.KanjiInfo getKanjiInfo(String character) {
        if (character == null || character.isEmpty()) {
            return null;
        }

        WordDTO.KanjiInfo cached = kanjiInfoCache.get(character);
        if (cached != null) {
            return cached;
        }

        try {
            String apiUrl = KANJI_API_URL + URLEncoder.encode(character, StandardCharsets.UTF_8);
            
            RequestEntity<Void> request = RequestEntity
                    .get(URI.create(apiUrl))
                    .header("User-Agent", "Mozilla/5.0")
                    .header("Accept", "application/json")
                    .build();

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.exchange(request, Map.class).getBody();

            if (response == null) {
                WordDTO.KanjiInfo emptyInfo = createEmptyKanjiInfo(character);
                kanjiInfoCache.put(character, emptyInfo);
                return emptyInfo;
            }

            WordDTO.KanjiInfo kanjiInfo = new WordDTO.KanjiInfo();
            kanjiInfo.setCharacter(character);
            kanjiInfo.setOnyomi(getStringListFromResponse(response, "on_readings"));
            kanjiInfo.setKunyomi(getStringListFromResponse(response, "kun_readings"));
            kanjiInfo.setMeanings(getStringListFromResponse(response, "meanings"));

            kanjiInfoCache.put(character, kanjiInfo);
            
            return kanjiInfo;

        } catch (Exception ex) {
            WordDTO.KanjiInfo emptyInfo = createEmptyKanjiInfo(character);
            kanjiInfoCache.put(character, emptyInfo);
            return emptyInfo;
        }
    }

    /**
     * Kiểm tra cache có còn hợp lệ không (chưa hết hạn)
     * 
     * @param cacheKey Key của cache entry
     * @return true nếu cache còn hợp lệ, false nếu không tồn tại hoặc đã hết hạn
     */
    private boolean isCacheValid(String cacheKey) {
        Long timestamp = cacheTimestamps.get(cacheKey);
        return timestamp != null && (System.currentTimeMillis() - timestamp) < CACHE_TTL;
    }
    
    /**
     * Xóa cache cũ nếu vượt quá giới hạn số lượng entries
     * Ưu tiên xóa các entries cũ nhất (LRU - Least Recently Used)
     */
    private void evictOldCacheIfNeeded() {
        if (maxCacheEntries <= 0) {
            return; // Không giới hạn
        }
        
        int currentSize = cache.size();
        if (currentSize >= maxCacheEntries) {
            // Tìm và xóa các entries cũ nhất
            List<Map.Entry<String, Long>> sortedEntries = new ArrayList<>(cacheTimestamps.entrySet());
            sortedEntries.sort(Map.Entry.comparingByValue()); // Sắp xếp theo timestamp (cũ nhất trước)
            
            int entriesToRemove = currentSize - maxCacheEntries + 1; // +1 để có chỗ cho entry mới
            for (int i = 0; i < entriesToRemove && i < sortedEntries.size(); i++) {
                String keyToRemove = sortedEntries.get(i).getKey();
                cache.remove(keyToRemove);
                cacheTimestamps.remove(keyToRemove);
            }
            
        }
    }

    /**
     * Xóa cache cho một query cụ thể
     * Xóa tất cả cache entries có key bắt đầu bằng query đã normalize
     * 
     * @param query Query cần xóa cache
     */
    public void clearCache(String query) {
        if (query != null) {
            String normalized = query.trim();
            cache.keySet().removeIf(key -> key.startsWith(normalized + "::"));
            cacheTimestamps.keySet().removeIf(key -> key.startsWith(normalized + "::"));
            negativeCache.keySet().removeIf(key -> key.startsWith(normalized + "::"));
        }
    }

    /**
     * Xóa toàn bộ cache (search cache, kanji info cache, negative cache)
     */
    public void clearAllCache() {
        cache.clear();
        cacheTimestamps.clear();
        kanjiInfoCache.clear();
        negativeCache.clear();
    }
    
    /**
     * Normalize JLPT level: "jlpt-n5" -> "N5", "n5" -> "N5", "5" -> "N5"
     */
    private String normalizeJlptLevel(String jlpt) {
        if (jlpt == null || jlpt.trim().isEmpty()) {
            return null;
        }
        
        String normalized = jlpt.trim().toLowerCase();
        
        if (normalized.startsWith(JLPT_PREFIX)) {
            normalized = normalized.substring(JLPT_PREFIX.length());
        }
        
        if (!normalized.startsWith("n")) {
            normalized = "n" + normalized;
        }
        
        return normalized.toUpperCase();
    }
    
    /**
     * Extract JLPT level từ tag (nếu tag là JLPT tag)
     * 
     * @param tag Tag từ Jisho API (ví dụ: "jlpt-n5")
     * @return JLPT level đã normalize (ví dụ: "N5") hoặc null nếu không phải JLPT tag
     */
    private String extractJlptFromTag(String tag) {
        if (tag == null || tag.trim().isEmpty()) {
            return null;
        }
        
        String lowerTag = tag.toLowerCase();
        if (lowerTag.startsWith(JLPT_PREFIX)) {
            return normalizeJlptLevel(tag);
        }
        
        return null;
    }
    
    /**
     * Lấy giá trị text từ JsonNode, trả về null nếu không tồn tại hoặc rỗng
     * 
     * @param node JsonNode chứa field
     * @param field Tên field cần lấy
     * @return Giá trị text hoặc null
     */
    private String textValue(JsonNode node, String field) {
        if (node == null || node.isMissingNode()) {
            return null;
        }
        JsonNode fieldNode = node.get(field);
        if (fieldNode == null || fieldNode.isMissingNode() || fieldNode.isNull()) {
            return null;
        }
        String value = fieldNode.asText();
        return value == null || value.isBlank() ? null : value;
    }
    
    /**
     * Lấy danh sách String từ response map
     */
    @SuppressWarnings("unchecked")
    private List<String> getStringListFromResponse(Map<String, Object> response, String key) {
        Object obj = response.get(key);
        if (obj instanceof List) {
            List<String> list = (List<String>) obj;
            return list != null && !list.isEmpty() ? list : null;
        }
        return null;
    }

    /**
     * Tạo empty KanjiInfo để cache khi lỗi hoặc không tìm thấy
     */
    private WordDTO.KanjiInfo createEmptyKanjiInfo(String character) {
        WordDTO.KanjiInfo emptyInfo = new WordDTO.KanjiInfo();
        emptyInfo.setCharacter(character);
        return emptyInfo;
    }

    /**
     * Extract danh sách String từ JsonNode array
     */
    private List<String> extractStringArray(JsonNode arrayNode) {
        List<String> result = new ArrayList<>();
        if (arrayNode.isArray()) {
            arrayNode.forEach(node -> {
                String value = node.asText();
                if (value != null && !value.isBlank()) {
                    result.add(value);
                }
            });
        }
        return result;
    }

    /**
     * Extract JLPT levels từ entry
     */
    private List<String> extractJlptLevels(JsonNode entry) {
        List<String> jlptLevels = new ArrayList<>();
        JsonNode jlptNode = entry.path("jlpt");
        if (jlptNode.isArray()) {
            jlptNode.forEach(node -> {
                String normalized = normalizeJlptLevel(node.asText());
                if (normalized != null && !jlptLevels.contains(normalized)) {
                    jlptLevels.add(normalized);
                }
            });
        }
        return jlptLevels;
    }

    /**
     * Extract JLPT level từ sense tags và thêm vào jlptLevels nếu chưa có
     */
    private void extractJlptFromSenseTags(JsonNode sense, List<String> jlptLevels) {
        JsonNode senseTagsNode = sense.path("tags");
        if (senseTagsNode.isArray()) {
            senseTagsNode.forEach(tagNode -> {
                String tag = tagNode.asText();
                if (!tag.isBlank()) {
                    String jlptLevel = extractJlptFromTag(tag);
                    if (jlptLevel != null && !jlptLevels.contains(jlptLevel)) {
                        jlptLevels.add(jlptLevel);
                    }
                }
            });
        }
    }

    /**
     * Extract các kanji characters từ word (Unicode range: 0x4E00-0x9FAF)
     * 
     * @param word Từ vựng cần extract kanji
     * @return Set các ký tự kanji unique, giữ nguyên thứ tự
     */
    private Set<String> extractKanjiCharacters(String word) {
        Set<String> uniqueKanji = new LinkedHashSet<>();
        if (word == null || word.isEmpty()) {
            return uniqueKanji;
        }
        
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (c >= KANJI_UNICODE_START && c <= KANJI_UNICODE_END) {
                uniqueKanji.add(String.valueOf(c));
            }
        }
        
        return uniqueKanji;
    }

    /**
     * Tạo cache key từ query và includeDetails flag
     * 
     * @param query Query string
     * @param includeDetails Có include details hay không
     * @return Cache key dạng "query::true/false"
     */
    private String buildCacheKey(String query, boolean includeDetails) {
        return query + "::" + includeDetails;
    }

    /**
     * Kiểm tra negative cache có còn hợp lệ không
     * Negative cache lưu các query không có kết quả để tránh gọi API lại
     * 
     * @param cacheKey Cache key
     * @return true nếu negative cache còn hợp lệ
     */
    private boolean isNegativeCacheValid(String cacheKey) {
        Long timestamp = negativeCache.get(cacheKey);
        return timestamp != null && (System.currentTimeMillis() - timestamp) < NEGATIVE_CACHE_TTL;
    }

    /**
     * Đánh dấu một query vào negative cache (query không có kết quả)
     * 
     * @param cacheKey Cache key của query
     */
    private void markNegativeCache(String cacheKey) {
        if (cacheKey != null) {
            negativeCache.put(cacheKey, System.currentTimeMillis());
        }
    }

    private void clearNegativeCache(String cacheKey) {
        if (cacheKey != null) {
            negativeCache.remove(cacheKey);
        }
    }

    private static class JishoApiException extends RuntimeException {
        public JishoApiException(String message) {
            super(message);
        }

        public JishoApiException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}

