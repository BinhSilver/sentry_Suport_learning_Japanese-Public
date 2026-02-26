package com.mycompany.sentry.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mycompany.sentry.dto.KanjiDetailDTO;
import com.mycompany.sentry.service.KanjiPythonService;
import com.mycompany.sentry.service.KanjiStrokeService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * REST API Controller để client gọi nhận diện Kanji và lấy thông tin Kanji.
 */
@RestController
@RequestMapping("/api/kanji")
@CrossOrigin(origins = "*")
public class KanjiApiController {

    @Autowired
    private KanjiPythonService pythonService;
    
    @Autowired
    private KanjiStrokeService kanjiStrokeService;
    
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final String KANJI_API_URL = "https://kanjiapi.dev/v1/kanji/";
    
    public KanjiApiController(org.springframework.boot.web.client.RestTemplateBuilder restTemplateBuilder) {
        // Cấu hình RestTemplate với timeout
        org.springframework.http.client.SimpleClientHttpRequestFactory requestFactory = 
            new org.springframework.http.client.SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) java.time.Duration.ofSeconds(5).toMillis());
        requestFactory.setReadTimeout((int) java.time.Duration.ofSeconds(10).toMillis());
        
        this.restTemplate = restTemplateBuilder
            .requestFactory(() -> requestFactory)
            .build();
    }

    /**
     * API endpoint để lấy thông tin chi tiết của một Kanji.
     * 
     * GET /api/kanji/{character}
     * Response: KanjiDetailDTO với strokes, readings, meanings, etc.
     */
    @GetMapping("/{character}")
    public ResponseEntity<KanjiDetailDTO> getKanjiDetail(@PathVariable("character") String character) {
        try {
            // Decode character từ URL
            String decodedCharacter = URLDecoder.decode(character, StandardCharsets.UTF_8);
            
            // Lấy stroke data từ KanjiStrokeService
            Optional<KanjiDetailDTO> strokeData = kanjiStrokeService.getKanjiDetail(decodedCharacter);
            
            KanjiDetailDTO dto;
            if (strokeData.isPresent()) {
                dto = strokeData.get();
            } else {
                // Tạo DTO mới nếu không có stroke data
                dto = new KanjiDetailDTO();
                dto.setCharacter(decodedCharacter);
            }
            
            // Lấy readings và meanings từ KanjiAPI
            try {
                String apiUrl = KANJI_API_URL + java.net.URLEncoder.encode(decodedCharacter, StandardCharsets.UTF_8);
                System.out.println("Gọi KanjiAPI: " + apiUrl);
                
                // Sử dụng RequestEntity với headers
                org.springframework.http.RequestEntity<Void> request = org.springframework.http.RequestEntity
                        .get(java.net.URI.create(apiUrl))
                        .header("User-Agent", "Mozilla/5.0")
                        .header("Accept", "application/json")
                        .build();
                
                org.springframework.http.ResponseEntity<String> responseEntity = restTemplate.exchange(
                        request,
                        String.class
                );
                
                String response = responseEntity.getBody();
                
                if (response != null && !response.isEmpty()) {
                    System.out.println("KanjiAPI response: " + response.substring(0, Math.min(200, response.length())));
                    JsonNode jsonNode = objectMapper.readTree(response);
                    
                    // Lấy kunyomi
                    if (jsonNode.has("kun_readings") && jsonNode.get("kun_readings").isArray()) {
                        List<String> kunyomi = new ArrayList<>();
                        jsonNode.get("kun_readings").forEach(node -> {
                            if (node.isTextual()) {
                                kunyomi.add(node.asText());
                            }
                        });
                        if (!kunyomi.isEmpty()) {
                            dto.setKunyomi(kunyomi);
                            System.out.println("Kunyomi: " + kunyomi);
                        }
                    }
                    
                    // Lấy onyomi
                    if (jsonNode.has("on_readings") && jsonNode.get("on_readings").isArray()) {
                        List<String> onyomi = new ArrayList<>();
                        jsonNode.get("on_readings").forEach(node -> {
                            if (node.isTextual()) {
                                onyomi.add(node.asText());
                            }
                        });
                        if (!onyomi.isEmpty()) {
                            dto.setOnyomi(onyomi);
                            System.out.println("Onyomi: " + onyomi);
                        }
                    }
                    
                    // Lấy meanings
                    if (jsonNode.has("meanings") && jsonNode.get("meanings").isArray()) {
                        List<String> meanings = new ArrayList<>();
                        jsonNode.get("meanings").forEach(node -> {
                            if (node.isTextual()) {
                                meanings.add(node.asText());
                            }
                        });
                        if (!meanings.isEmpty()) {
                            dto.setMeanings(meanings);
                            System.out.println("Meanings: " + meanings);
                        }
                    }
                    
                    // Lấy stroke count nếu chưa có
                    if (dto.getStrokeCount() == null && jsonNode.has("stroke_count")) {
                        dto.setStrokeCount(jsonNode.get("stroke_count").asInt());
                    }
                } else {
                    System.err.println("KanjiAPI trả về response null hoặc rỗng cho: " + decodedCharacter);
                }
            } catch (org.springframework.web.client.RestClientException e) {
                System.err.println("Lỗi khi gọi KanjiAPI cho '" + decodedCharacter + "': " + e.getMessage());
                e.printStackTrace();
            } catch (Exception e) {
                System.err.println("Lỗi khi parse response từ KanjiAPI cho '" + decodedCharacter + "': " + e.getMessage());
                e.printStackTrace();
            }
            
            return ResponseEntity.ok(dto);
            
        } catch (Exception e) {
            System.err.println("Error getting kanji detail: " + e.getMessage());
            e.printStackTrace();
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * API endpoint để client gửi strokes và nhận kết quả nhận diện Kanji.
     * 
     * POST /api/kanji/draw
     * Request body: {
     *   "strokes": [x1, y1, x2, y2, x3, y3, x4, y4, ...]
     * }
     * 
     * Response: {
     *   "result": "木",
     *   "confidence": 0.92
     * }
     */
    @PostMapping("/draw")
    public ResponseEntity<?> drawKanji(@RequestBody Map<String, Object> req) {
        @SuppressWarnings("unchecked")
        List<Integer> strokes = (List<Integer>) req.get("strokes");
        
        if (strokes == null || strokes.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Strokes không được để trống"));
        }
        
        Map<String, Object> result = pythonService.recognizeKanji(strokes);
        return ResponseEntity.ok(result);
    }
}
