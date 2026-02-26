package com.mycompany.sentry.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.RequestEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Service gọi Python FastAPI server để nhận diện Kanji.
 */
@Service
public class KanjiPythonService {

    private static final Logger log = LoggerFactory.getLogger(KanjiPythonService.class);

    private final RestTemplate restTemplate;
    private final URI endpoint;

    public KanjiPythonService(
            RestTemplateBuilder builder,
            @Value("${python.server.url:http://localhost:8000}") String pythonServerUrl) {

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) Duration.ofSeconds(2).toMillis());
        requestFactory.setReadTimeout((int) Duration.ofSeconds(5).toMillis());

        this.restTemplate = builder
                .requestFactory(() -> requestFactory)
                .build();
        
        // Tạo endpoint URL từ python.server.url
        String endpointUrl = pythonServerUrl.endsWith("/") 
            ? pythonServerUrl + "api/kanji/recognize" 
            : pythonServerUrl + "/api/kanji/recognize";
        this.endpoint = URI.create(endpointUrl);
    }

    /**
     * Nhận diện Kanji từ danh sách strokes (đơn giản - list of integers).
     * 
     * @param strokes Danh sách số nguyên đại diện cho strokes [x1, y1, x2, y2, ...]
     * @return Map chứa result và confidence
     */
    public Map<String, Object> recognizeKanji(List<Integer> strokes) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("strokes", strokes);

            RequestEntity<Map<String, Object>> entity = RequestEntity
                    .post(endpoint)
                    .body(body);

            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.exchange(
                    entity, 
                    Map.class
            ).getBody();

            return Optional.ofNullable(response)
                    .orElseGet(() -> {
                        Map<String, Object> defaultResponse = new HashMap<>();
                        defaultResponse.put("result", "");
                        defaultResponse.put("confidence", 0.0);
                        return defaultResponse;
                    });
        } catch (RestClientException ex) {
            log.warn("Không thể gọi dịch vụ Python nhận diện Kanji: {}", ex.getMessage());
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("result", "");
            errorResponse.put("confidence", 0.0);
            return errorResponse;
        }
    }
}


