package com.mycompany.sentry.service;

import com.mycompany.sentry.config.OpenRouterConfig;
import com.mycompany.sentry.dto.AIContentRequest;
import com.mycompany.sentry.dto.AIRequest;
import com.mycompany.sentry.dto.AIResponse;
import com.mycompany.sentry.service.CourseService;
import com.mycompany.sentry.util.PromptBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@Service
public class AIService {

    @Autowired
    private OpenRouterConfig config;

    @Autowired
    private CourseService courseService;

    @Autowired
    private PromptBuilder promptBuilder;

    private final RestTemplate restTemplate = new RestTemplate();

    public AIResponse chat(AIRequest request) {
        try {
            // Build system prompt based on JLPT level
            String systemPrompt = buildSystemPrompt(request.getJlptLevel());

            // Build request body
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", "qwen/qwen3-14b");

            Map<String, Object> systemMessage = new HashMap<>();
            systemMessage.put("role", "system");
            systemMessage.put("content", systemPrompt);

            Map<String, Object> userMessage = new HashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", request.getMessage());

            requestBody.put("messages", new Object[]{systemMessage, userMessage});

            // Build headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + config.getApiKey());
            headers.set("HTTP-Referer", config.getSiteUrl());
            headers.set("X-Title", config.getSiteName());

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            // Make API call
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                config.getApiUrl() + "/chat/completions",
                HttpMethod.POST,
                entity,
                new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {}
            );

            if (response.getStatusCode() == HttpStatus.OK) {
                Map<String, Object> responseBody = response.getBody();
                Object choices = responseBody.get("choices");
                if (choices instanceof java.util.List) {
                    @SuppressWarnings("unchecked")
                    java.util.List<Map<String, Object>> choiceList = (java.util.List<Map<String, Object>>) choices;
                    if (!choiceList.isEmpty()) {
                        Map<String, Object> firstChoice = choiceList.get(0);
                        @SuppressWarnings("unchecked")
                        Map<String, Object> message = (Map<String, Object>) firstChoice.get("message");
                        String content = (String) message.get("content");
                        return new AIResponse(content, true, null);
                    }
                }
            }

            return new AIResponse(null, false, "Không nhận được phản hồi từ AI");

        } catch (Exception e) {
            return new AIResponse(null, false, e.getMessage());
        }
    }

    public AIResponse call(AIRequest request) {
        try {
            System.out.println("=== AI CALL REQUEST DEBUG ===");
            System.out.println("Message: " + request.getMessage());
            System.out.println("JLPT Level: " + request.getJlptLevel());
            System.out.println("Language: " + request.getLanguage());
            System.out.println("============================");

            // Build system prompt for AI Call using PromptBuilder
            String systemPrompt = promptBuilder.buildAICallPrompt(request.getJlptLevel(), request.getLanguage());

            // Build request body
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", "qwen/qwen3-14b");

            Map<String, Object> systemMessage = new HashMap<>();
            systemMessage.put("role", "system");
            systemMessage.put("content", systemPrompt);

            Map<String, Object> userMessage = new HashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", request.getMessage());

            requestBody.put("messages", new Object[]{systemMessage, userMessage});

            // Build headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + config.getApiKey());
            headers.set("HTTP-Referer", config.getSiteUrl());
            headers.set("X-Title", config.getSiteName());

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            // Make API call
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                config.getApiUrl() + "/chat/completions",
                HttpMethod.POST,
                entity,
                new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {}
            );

            if (response.getStatusCode() == HttpStatus.OK) {
                Map<String, Object> responseBody = response.getBody();
                Object choices = responseBody.get("choices");
                if (choices instanceof java.util.List) {
                    @SuppressWarnings("unchecked")
                    java.util.List<Map<String, Object>> choiceList = (java.util.List<Map<String, Object>>) choices;
                    if (!choiceList.isEmpty()) {
                        Map<String, Object> firstChoice = choiceList.get(0);
                        @SuppressWarnings("unchecked")
                        Map<String, Object> message = (Map<String, Object>) firstChoice.get("message");
                        String content = (String) message.get("content");
                        return new AIResponse(content, true, null);
                    }
                }
            }

            return new AIResponse(null, false, "Không nhận được phản hồi từ AI");

        } catch (Exception e) {
            return new AIResponse(null, false, e.getMessage());
        }
    }

    public AIResponse generateContent(AIContentRequest request) {
        try {
            // Build system prompt based on content type and level
            String systemPrompt = buildContentSystemPrompt(request.getType(), request.getLevel(), request.getTextbookLesson(), request.getInputMode(), request.getLanguage());

            // Build user message
            String userMessage = buildContentUserMessage(request.getType(), request.getText(), request.getTextbookLesson(), request.getInputMode());

            // Debug logging - what we send to AI
            System.out.println("=== AI REQUEST DEBUG ===");
            System.out.println("Type: " + request.getType());
            System.out.println("Level: " + request.getLevel());
            System.out.println("Input Mode: " + request.getInputMode());
            System.out.println("Language: " + request.getLanguage());
            System.out.println("Text: " + request.getText());
            System.out.println("Textbook Lesson: " + request.getTextbookLesson());
            System.out.println("System Prompt: " + systemPrompt);
            System.out.println("User Message: " + userMessage);
            System.out.println("========================");

            // Build request body
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", "qwen/qwen3-14b");

            Map<String, Object> systemMessage = new HashMap<>();
            systemMessage.put("role", "system");
            systemMessage.put("content", systemPrompt);

            Map<String, Object> userMessageObj = new HashMap<>();
            userMessageObj.put("role", "user");
            userMessageObj.put("content", userMessage);

            requestBody.put("messages", new Object[]{systemMessage, userMessageObj});

            // Debug logging - full request body
            System.out.println("=== FULL REQUEST BODY ===");
            System.out.println("Request Body: " + requestBody);
            System.out.println("==========================");

            // Build headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + config.getApiKey());
            headers.set("HTTP-Referer", config.getSiteUrl());
            headers.set("X-Title", config.getSiteName());

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            // Make API call
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                config.getApiUrl() + "/chat/completions",
                HttpMethod.POST,
                entity,
                new org.springframework.core.ParameterizedTypeReference<Map<String, Object>>() {}
            );

            if (response.getStatusCode() == HttpStatus.OK) {
                Map<String, Object> responseBody = response.getBody();
                Object choices = responseBody.get("choices");
                if (choices instanceof java.util.List) {
                    @SuppressWarnings("unchecked")
                    java.util.List<Map<String, Object>> choiceList = (java.util.List<Map<String, Object>>) choices;
                    if (!choiceList.isEmpty()) {
                        Map<String, Object> firstChoice = choiceList.get(0);
                        @SuppressWarnings("unchecked")
                        Map<String, Object> message = (Map<String, Object>) firstChoice.get("message");
                        String content = (String) message.get("content");

                        // Debug logging - what AI responds
                        System.out.println("=== AI RESPONSE DEBUG ===");
                        System.out.println("Raw AI Response: " + content);
                        System.out.println("=========================");

                        // Parse AI response to structured content
                        Object parsedContent = parseAIContentResponse(request.getType(), content);

                        // Debug logging - parsed content
                        System.out.println("=== PARSED CONTENT DEBUG ===");
                        System.out.println("Parsed Content: " + parsedContent);
                        System.out.println("Content Type: " + (parsedContent != null ? parsedContent.getClass().getSimpleName() : "null"));
                        System.out.println("============================");

                        return new AIResponse(parsedContent, true, null);
                    }
                }
            }

            return new AIResponse(null, false, "Không nhận được phản hồi từ AI");

        } catch (Exception e) {
            return new AIResponse(null, false, e.getMessage());
        }
    }

    private String buildContentSystemPrompt(String type, String level, String textbookLesson, String inputMode, String language) {
        String basePrompt = "";

        // Add language instruction
        String languageInstruction = "";
        if ("vi".equals(language)) {
            languageInstruction = "IMPORTANT: Respond ONLY in Vietnamese language. Provide all explanations, examples, and descriptions in Vietnamese. Do not include English translations.";
        } else {
            languageInstruction = "IMPORTANT: Respond ONLY in English language. Provide all explanations, examples, and descriptions in English. Do not include other languages.";
        }

        // Add source reference instruction
        String sourceInstruction = "When creating content, base your examples and information on authentic Japanese learning resources. Reference content similar to what you would find on educational sites like https://www.vnjpclub.com/ for accurate and authentic Japanese language examples. ";
        String brevityInstruction = "CRITICAL: Keep ALL responses extremely brief and focused. Maximum 5-7 lines. Use bullet points for clarity. No long paragraphs. ";

        if ("textbook".equals(inputMode) && textbookLesson != null && !textbookLesson.trim().isEmpty()) {
            // When using textbook mode, create content based on lesson name
            basePrompt = "You are a Japanese language expert. Your task is to create high-quality educational content for the specified textbook lesson. ";
            basePrompt += "Create appropriate examples and content that are suitable for the textbook lesson: " + textbookLesson + ". ";
            basePrompt += "Generate realistic examples that would typically appear in this lesson. ";
            basePrompt += languageInstruction + " ";
            basePrompt += sourceInstruction;
            basePrompt += brevityInstruction;
        } else {
            // When using text mode, extract content from provided Japanese text
            basePrompt = "You are a Japanese language expert. Your task is to create high-quality educational content from the provided Japanese text. ";
            basePrompt += "ALWAYS use exact characters, sentences, and words from the input text; DO NOT imagine or add content that doesn't exist in the text. " +
                         "If you need to create new examples, only use words and structures that exist in the text. ";
            basePrompt += languageInstruction + " ";
            basePrompt += sourceInstruction;
            basePrompt += brevityInstruction;

            // Add textbook lesson context if provided (even in text mode)
            if (textbookLesson != null && !textbookLesson.trim().isEmpty()) {
                basePrompt += "The content should be based on textbook lesson: " + textbookLesson + ". " +
                             "Create examples and content that are appropriate for this specific lesson. ";
            }
        }

        switch (type.toLowerCase()) {
            case "grammar":
                String grammarInstruction = "";
                if (!"all".equals(level) && level != null) {
                    grammarInstruction = "Only select grammar points suitable for JLPT " + level + " level. ";
                }
                return basePrompt + grammarInstruction +
                       "TASK: Extract ALL grammar points that actually appear in the input text. " +
                       "Title must be short word/phrase representing grammar (e.g. 'ために', 'ます', 'を', 'は'). DO NOT write title as sentence explanation. " +
                       "RULES: 1. Do not add grammar not in text. 2. If ≥2-3 points exist, list all. 3. Example must be original sentence or created using only words/structures in text. " +
                       "OUTPUT (JSON only): {\"items\": [{\"title\":\"ために\",\"structure\":\"Noun/Verb (dictionary form) + ために\",\"meaning\":\"purpose / because\",\"usage\":\"express purpose or reason\",\"example\":\"...\"}], \"note\":\"if needed\"}";

            case "kanji":
                String kanjiInstruction = "";
                if (!"all".equals(level) && level != null) {
                    switch (level.toUpperCase()) {
                        case "N5": kanjiInstruction = "Only select kanji from JLPT N5 (80 basic kanji) if they appear in the text. "; break;
                        case "N4": kanjiInstruction = "Only select kanji from JLPT N5-N4 (300 kanji) if they appear in the text. "; break;
                        case "N3": kanjiInstruction = "Only select kanji from JLPT N5-N3 (650 kanji) if they appear in the text. "; break;
                        case "N2": kanjiInstruction = "Only select kanji from JLPT N5-N2 (1000 kanji) if they appear in the text. "; break;
                        case "N1": kanjiInstruction = "Can include complex kanji from JLPT N1 if they appear in the text. "; break;
                    }
                }
                return basePrompt + kanjiInstruction +
                       "TASK: Find and extract ALL kanji characters that appear in the text (each character once, remove duplicates). " +
                       "RULES: 1. Tokenize by character. Example: '食べ物' -> extract 食, 物. 2. Deduplicate by character; sort by first appearance. 3. If unsure of reading/meaning, set to null. " +
                       "OUTPUT (JSON only): {\"count\": number_of_kanji, \"items\": [{\"character\":\"食\",\"onyomi\":\"ショク\",\"kunyomi\":\"たべる\",\"meaning\":\"eat\"}], \"note\":\"only includes kanji in text\"}";

            case "vocabulary":
                String vocabInstruction = "";
                if (!"all".equals(level) && level != null) {
                    vocabInstruction = "Only select vocabulary suitable for JLPT " + level + " level if they appear in the text. ";
                }
                return basePrompt + vocabInstruction +
                       "TASK: Find and extract ALL important vocabulary/phrases that actually exist in the text (compound words, phrases, nouns, verbs). " +
                       "RULES: 1. Word/phrase must be exact substring of text. 2. Return minimum of existing words. 3. DO NOT invent new meanings. " +
                       "OUTPUT (JSON only): {\"count\": number_of_words, \"items\": [{\"word\":\"食べ物\",\"reading\":\"たべもの\",\"meaning\":\"food\",\"example\":\"食べ物を買う\"}], \"note\":\"if needed\"}";

            default:
                return basePrompt + "Tự động phát hiện loại nội dung (grammar/kanji/vocabulary) và tạo nội dung phù hợp. " +
                       "Trả về JSON với format phù hợp cho loại nội dung được phát hiện.";
        }
    }

    private String buildContentUserMessage(String type, String text, String textbookLesson, String inputMode) {
        if ("textbook".equals(inputMode) && textbookLesson != null && !textbookLesson.trim().isEmpty()) {
            // In textbook mode, only send the lesson name
            return type.toLowerCase() + ": Create content for textbook lesson - " + textbookLesson;
        } else {
            // In text mode, send the Japanese text
            String message = type.toLowerCase() + ":" + text;
            if (textbookLesson != null && !textbookLesson.trim().isEmpty()) {
                message += "\nTextbook Lesson: " + textbookLesson;
            }
            return message;
        }
    }

    private Object parseAIContentResponse(String type, String aiResponse) {
        try {
            // Clean the response (remove markdown formatting if any)
            String cleaned = aiResponse.trim();
            if (cleaned.startsWith("```json")) {
                cleaned = cleaned.substring(7);
            }
            if (cleaned.endsWith("```")) {
                cleaned = cleaned.substring(0, cleaned.length() - 3);
            }
            cleaned = cleaned.trim();

            // Remove bold markdown formatting (**text**)
            cleaned = cleaned.replaceAll("\\*\\*", "");

            // Parse JSON
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            return mapper.readValue(cleaned, Object.class);

        } catch (Exception e) {
            // If parsing fails, return the raw response (also clean it)
            String cleanedFallback = aiResponse.replaceAll("\\*\\*", "");
            return cleanedFallback;
        }
    }

    private String buildSystemPrompt(String jlptLevel) {
        // Lấy thông tin khóa học từ database
        String coursesInfo = courseService.getCoursesInfoForAI();
        System.out.println("=== COURSES INFO FOR AI ===");
        System.out.println(coursesInfo);
        System.out.println("===========================");

        String basePrompt = "Bạn là Sentry, trợ lý AI chuyên về tiếng Nhật và tư vấn khóa học. " +
                           "LUÔN trả lời bằng NGÔN NGỮ mà người dùng đang sử dụng (tiếng Việt, tiếng Anh, hoặc tiếng Nhật). " +
                           "KHÔNG dùng dấu ** hoặc bold markdown. " +
                           "QUAN TRỌNG: Luôn trả lời NGẮN GỌN, TÍNH TÚY. Mỗi ý một dòng. " +
                           "Format: Mỗi ý chính trên 1 dòng riêng biệt. " +
                           "Nếu chữa ngữ pháp: Dùng format [Giải thích: lỗi + sửa + nghĩa]. " +
                           "Ví dụ: 食べ物が多すぎる。[Giải thích: lỗi thiếu が và る, sửa: 食べ物 + が + 多すぎる, nghĩa: Thức ăn quá nhiều] " +
                           "TỐI ĐA 5-7 dòng cho mỗi câu trả lời. " +
                           "\n\nTHÔNG TIN KHÓA HỌC:\n" + coursesInfo;

        switch (jlptLevel.toUpperCase()) {
            case "N5":
                return basePrompt + "JLPT N5: Dùng kanji cơ bản. Trả lời rất ngắn gọn, đơn giản.";
            case "N4":
                return basePrompt + "JLPT N4: Dùng kanji trung cấp. Trả lời ngắn gọn, có ví dụ cơ bản.";
            case "N3":
                return basePrompt + "JLPT N3: Dùng kanji nâng cao. Trả lời súc tích, tập trung ý chính.";
            case "N2":
                return basePrompt + "JLPT N2: Kanji phức tạp. Trả lời ngắn gọn, đúng trọng tâm.";
            case "N1":
                return basePrompt + "JLPT N1: Kanji rất phức tạp. Trả lời cực kỳ súc tích, chỉ ý chính.";
            default:
                return basePrompt + "Trả lời ngắn gọn, phù hợp trình độ.";
        }
    }

    /**
     * Method test để kiểm tra việc lấy thông tin courses
     */
    public String getCoursesInfoForTesting() {
        return courseService.getCoursesInfoForAI();
    }

    /**
     * Method test để kiểm tra prompt của AI Call
     */
    public String getAICallPromptForTesting(String jlptLevel, String language) {
        return promptBuilder.buildAICallPrompt(jlptLevel, language);
    }
}
