package com.mycompany.sentry.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service để dịch nghĩa tiếng Anh sang tiếng Việt
 * Sử dụng DeepL API để dịch thuật
 */
@Service
public class TranslationService {

    private static final Logger log = LoggerFactory.getLogger(TranslationService.class);
    
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Map<String, String> translationCache = new ConcurrentHashMap<>();
    private final String deeplApiKey;
    private final String deeplApiUrl;
    private final int apiTimeout;
    private final int maxMeaningsPerWord;
    
    public TranslationService(
            RestTemplateBuilder builder,
            @org.springframework.beans.factory.annotation.Value("${deepl.api.key:}") String deeplApiKey,
            @org.springframework.beans.factory.annotation.Value("${deepl.api.url:https://api-free.deepl.com}") String deeplApiUrl,
            @org.springframework.beans.factory.annotation.Value("${deepl.api.timeout:5}") int apiTimeout,
            @org.springframework.beans.factory.annotation.Value("${dictionary.translation.max-meanings-per-word:2}") int maxMeaningsPerWord) {
        
        this.deeplApiKey = deeplApiKey;
        this.deeplApiUrl = deeplApiUrl;
        this.apiTimeout = apiTimeout;
        this.maxMeaningsPerWord = maxMeaningsPerWord;
        
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) Duration.ofSeconds(Math.min(apiTimeout, 3)).toMillis());
        requestFactory.setReadTimeout((int) Duration.ofSeconds(apiTimeout).toMillis());

        this.restTemplate = builder
                .requestFactory(() -> requestFactory)
                .build();
        
        if (deeplApiKey == null || deeplApiKey.trim().isEmpty() || deeplApiKey.equals("YOUR_DEEPL_API_KEY_HERE")) {
            log.warn("DeepL API key chưa được cấu hình. Dịch thuật sẽ không hoạt động.");
        }
    }

    /**
     * Làm sạch text trước khi dịch: loại bỏ HTML tags, ký tự control, giới hạn độ dài
     * 
     * @param text Text cần làm sạch
     * @return Text đã được làm sạch hoặc null nếu input không hợp lệ
     */
    private String cleanText(String text) {
        if (text == null) return null;
        String cleaned = text.replaceAll("<[^>]+>", "");
        cleaned = cleaned.replaceAll("[\\x00-\\x1F\\x7F]", "").trim();
        if (cleaned.length() > 500) {
            cleaned = cleaned.substring(0, 500);
        }
        return cleaned;
    }

    /**
     * Dịch một đoạn text từ tiếng Anh sang tiếng Việt
     * Sử dụng DeepL API và cache để tối ưu hiệu suất
     * 
     * @param text Text cần dịch
     * @return Text đã dịch sang tiếng Việt, hoặc null nếu dịch thất bại hoặc API key chưa được cấu hình
     */
    public String translateToVietnamese(String text) {
        if (text == null || text.trim().isEmpty()) {
            return text;
        }

        if (deeplApiKey == null || deeplApiKey.trim().isEmpty() || deeplApiKey.equals("YOUR_DEEPL_API_KEY_HERE")) {
            return null;
        }

        String normalizedText = cleanText(text.trim());
        if (normalizedText == null || normalizedText.isEmpty()) {
            return null;
        }
        
        if (translationCache.containsKey(normalizedText)) {
            return translationCache.get(normalizedText);
        }

        try {
            String apiEndpoint = deeplApiUrl.endsWith("/") 
                ? deeplApiUrl + "v2/translate" 
                : deeplApiUrl + "/v2/translate";
            
            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("text", normalizedText);
            body.add("source_lang", "EN");
            body.add("target_lang", "VI");
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            headers.set("Authorization", "DeepL-Auth-Key " + deeplApiKey);
            
            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);
            
            ResponseEntity<String> response = restTemplate.exchange(
                    URI.create(apiEndpoint),
                    HttpMethod.POST,
                    request,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode jsonResponse = objectMapper.readTree(response.getBody());
                JsonNode translations = jsonResponse.get("translations");
                
                if (translations != null && translations.isArray() && translations.size() > 0) {
                    String translatedText = translations.get(0).get("text").asText();
                    if (translatedText != null && !translatedText.trim().isEmpty() && !translatedText.equals(normalizedText)) {
                        translationCache.put(normalizedText, translatedText);
                        return translatedText;
                    }
                }
            }
        } catch (RestClientException ex) {
            log.warn("Lỗi khi dịch bằng DeepL API: {}", ex.getMessage());
        } catch (Exception ex) {
            log.warn("Lỗi không mong đợi khi dịch: {}", ex.getMessage());
        }

        return null;
    }

    /**
     * Batch dịch nhiều text trong 1 request để tối ưu số lượng API calls
     * DeepL hỗ trợ batch bằng cách thêm nhiều "text" parameters trong form-encoded data
     * 
     * @param texts Danh sách text cần dịch
     * @return Danh sách text đã dịch, tương ứng với thứ tự input
     */
    private List<String> batchTranslate(List<String> texts) {
        if (texts == null || texts.isEmpty()) {
            return Collections.emptyList();
        }

        if (deeplApiKey == null || deeplApiKey.trim().isEmpty() || deeplApiKey.equals("YOUR_DEEPL_API_KEY_HERE")) {
            return Collections.emptyList();
        }

        List<String> cleanedTexts = new ArrayList<>();
        for (String text : texts) {
            String cleaned = cleanText(text);
            if (cleaned != null && !cleaned.isEmpty() && !cleanedTexts.contains(cleaned)) {
                cleanedTexts.add(cleaned);
            }
        }

        if (cleanedTexts.isEmpty()) {
            return Collections.emptyList();
        }

        try {
            String apiEndpoint = deeplApiUrl.endsWith("/") 
                ? deeplApiUrl + "v2/translate" 
                : deeplApiUrl + "/v2/translate";
            
            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            for (String text : cleanedTexts) {
                body.add("text", text);
            }
            body.add("source_lang", "EN");
            body.add("target_lang", "VI");
            
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            headers.set("Authorization", "DeepL-Auth-Key " + deeplApiKey);
            
            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);
            
            ResponseEntity<String> response = restTemplate.exchange(
                    URI.create(apiEndpoint),
                    HttpMethod.POST,
                    request,
                    String.class
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                JsonNode jsonResponse = objectMapper.readTree(response.getBody());
                JsonNode translations = jsonResponse.get("translations");
                
                if (translations != null && translations.isArray()) {
                    List<String> results = new ArrayList<>();
                    for (int i = 0; i < translations.size() && i < cleanedTexts.size(); i++) {
                        String translatedText = translations.get(i).get("text").asText();
                        String originalText = cleanedTexts.get(i);
                        
                        if (translatedText != null && !translatedText.trim().isEmpty() && !translatedText.equals(originalText)) {
                            results.add(translatedText);
                            translationCache.put(originalText, translatedText);
                        }
                    }
                    return results;
                }
            }
        } catch (Exception ex) {
            log.warn("Lỗi khi batch dịch: {}", ex.getMessage());
        }

        return Collections.emptyList();
    }

    /**
     * Dịch danh sách nghĩa từ tiếng Anh sang tiếng Việt
     * Sử dụng batch translation và cache để tối ưu hiệu suất
     * Chỉ dịch số lượng nghĩa giới hạn theo cấu hình maxMeaningsPerWord
     * 
     * @param meanings Danh sách nghĩa tiếng Anh
     * @return Danh sách nghĩa tiếng Việt tương ứng
     */
    public List<String> translateMeanings(List<String> meanings) {
        if (meanings == null || meanings.isEmpty()) {
            return Collections.emptyList();
        }

        List<String> meaningsToTranslate = meanings.size() > maxMeaningsPerWord 
            ? meanings.subList(0, maxMeaningsPerWord)
            : meanings;

        List<String> cachedResults = new ArrayList<>();
        List<String> toTranslate = new ArrayList<>();
        
        for (String meaning : meaningsToTranslate) {
            if (meaning != null && !meaning.trim().isEmpty()) {
                String cleaned = cleanText(meaning.trim());
                if (cleaned != null && !cleaned.isEmpty()) {
                    if (translationCache.containsKey(cleaned)) {
                        cachedResults.add(translationCache.get(cleaned));
                    } else {
                        toTranslate.add(cleaned);
                    }
                }
            }
        }

        List<String> translatedResults = toTranslate.isEmpty() 
            ? Collections.emptyList() 
            : batchTranslate(toTranslate);

        List<String> allResults = new ArrayList<>(cachedResults);
        allResults.addAll(translatedResults);

        return allResults;
    }

    /**
     * Xóa toàn bộ cache dịch thuật
     */
    public void clearCache() {
        translationCache.clear();
    }
}

