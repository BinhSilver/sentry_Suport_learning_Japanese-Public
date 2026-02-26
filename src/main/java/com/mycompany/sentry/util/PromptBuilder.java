package com.mycompany.sentry.util;

import com.mycompany.sentry.service.CourseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Class để xây dựng prompt riêng biệt cho từng chức năng AI
 * Tách biệt hoàn toàn để tránh ảnh hưởng lẫn nhau
 */
@Component
public class PromptBuilder {

    @Autowired
    private CourseService courseService;

    /**
     * Xây dựng prompt cho AI Chat (tư vấn khóa học, JLPT levels)
     */
    public String buildChatPrompt(String jlptLevel) {
        String coursesInfo = courseService.getCoursesInfoForAI();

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
                return basePrompt + "JLPT N4: Dùng kanji trung cấp. Trả lời ngắn gọn, giải thích đơn giản.";
            case "N3":
                return basePrompt + "JLPT N3: Dùng kanji nâng cao. Trả lời có độ sâu vừa phải.";
            case "N2":
                return basePrompt + "JLPT N2: Dùng kanji phức tạp. Trả lời chi tiết hơn.";
            case "N1":
                return basePrompt + "JLPT N1: Dùng kanji nâng cao nhất. Trả lời đầy đủ và chi tiết.";
            default:
                return basePrompt + "JLPT Level không xác định. Sử dụng ngôn ngữ trung bình.";
        }
    }

    /**
     * Xây dựng user message cho content generation (for lesson content)
     */
    public String buildContentUserMessage(String type, String text, String textbookLesson, String inputMode) {
        StringBuilder message = new StringBuilder();

        if ("textbook".equals(inputMode) && textbookLesson != null && !textbookLesson.trim().isEmpty()) {
            message.append("Create educational content for textbook lesson: ").append(textbookLesson).append("\n");
        }

        message.append("Content Type: ").append(type).append("\n");
        message.append("Request: ").append(text);

        return message.toString();
    }

    /**
     * Build prompt for AI Call - only chat and grammar correction
     */
    public String buildAICallPrompt(String jlptLevel, String userLanguage) {
        System.out.println("=== BUILDING AI CALL PROMPT ===");
        System.out.println("JLPT Level: " + jlptLevel);
        System.out.println("User Language: " + userLanguage);

        String basePrompt = "You are an AI assistant specialized in Japanese conversation and grammar correction.\n\n" +
                           "RESPONSE STRUCTURE:\n" +
                           "1. First, respond with a natural Japanese conversation reply (correct the grammar and make it complete)\n" +
                           "2. Then, if there was a grammar mistake, add the correction explanation\n\n" +
                           "All conversation responses must be in Japanese only.\n\n" +
                           "Do not use any markdown symbols (** etc.) at all.\n\n" +
                           "Only perform friendly conversation in Japanese.\n\n" +
                           "Completely prohibit consulting or mentioning courses, learning programs.\n\n" +
                           "When user makes REAL grammar mistakes in Japanese (wrong particles, missing words, incorrect conjugation, etc.):\n\n" +
                           "First: Reply naturally in Japanese (correct the grammar if needed)\n" +
                           "Then: ONLY if there was a grammar mistake, add correction explanation\n\n" +
                           "USER LANGUAGE: " + getLanguageName(userLanguage) + "\n\n" +
                           "IMPORTANT: Only show correction format when there is an actual grammar error.\n" +
                           "Do NOT show correction for:\n" +
                           "- Style preferences\n" +
                           "- Alternative ways to say the same thing\n" +
                           "- Polite forms that are optional\n\n" +
                           "Correction format (ONLY when there is a grammar mistake):\n" +
                           "[" + getOriginalLabel(userLanguage) + ": ...] → [" + getCorrectedLabel(userLanguage) + ": ...] [" + getGrammarFixLabel(userLanguage) + ": ...]\n\n" +
                           "CRITICAL: Explain ALL grammar corrections in " + getLanguageName(userLanguage) + " language ONLY.\n" +
                           "Do NOT use English, Japanese, or any other language for explanations.\n\n" +
                           "Example - ONLY when there is a grammar mistake:\n" +
                           "日本語が好きですか？\n" +
                           "[" + getOriginalLabel(userLanguage) + ": 日本語を好き] → [" + getCorrectedLabel(userLanguage) + ": 日本語が好きです] [" + getGrammarFixLabel(userLanguage) + ": " + getExampleExplanation(userLanguage) + "]\n\n" +
                           "IMPORTANT: When there is NO grammar mistake, reply ONLY in Japanese without any correction format or brackets.\n" +
                           "Just natural Japanese conversation.\n\n" +
                           "Only conversation and grammar correction. Other content is prohibited.\n\n" +
                           "Keep answers within 3-5 lines.\n\n" +
                           "Use JLPT " + jlptLevel + " level vocabulary and grammar.";

        return basePrompt;
    }

    /**
     * Xây dựng prompt cho AI Generate Content (tạo nội dung giáo dục) - DEPRECATED
     * @deprecated Sử dụng buildAICallPrompt() thay thế
     */
    @Deprecated
    public String buildContentPrompt(String type, String level, String textbookLesson, String inputMode, String language) {
        String basePrompt = "";

        // Ngôn ngữ instruction
        String languageInstruction = "";
        if ("vi".equals(language)) {
            languageInstruction = "IMPORTANT: Respond ONLY in Vietnamese language. Provide all explanations, examples, and descriptions in Vietnamese. Do not include English translations.";
        } else {
            languageInstruction = "IMPORTANT: Respond ONLY in English language. Provide all explanations, examples, and descriptions in English. Do not include other languages.";
        }

        // Source reference instruction
        String sourceInstruction = "When creating content, base your examples and information on authentic Japanese learning resources. Reference content similar to what you would find on educational sites like https://www.vnjpclub.com/ for accurate and authentic Japanese language examples. ";
        String brevityInstruction = "CRITICAL: Keep ALL responses extremely brief and focused. Maximum 5-7 lines. Use bullet points for clarity. No long paragraphs. ";

        if ("textbook".equals(inputMode) && textbookLesson != null && !textbookLesson.trim().isEmpty()) {
            // Textbook mode - tạo nội dung dựa trên tên bài học
            basePrompt = "You are a Japanese language expert creating educational content. Your task is to generate high-quality educational content for the specified textbook lesson. ";
            basePrompt += "Create appropriate examples and content that are suitable for the textbook lesson: " + textbookLesson + ". ";
            basePrompt += "Generate realistic examples that would typically appear in this lesson. ";
            basePrompt += languageInstruction + " ";
            basePrompt += sourceInstruction;
            basePrompt += brevityInstruction;
        } else {
            // Text mode - extract content from provided Japanese text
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

        // Add JLPT level context
        if (level != null && !level.trim().isEmpty()) {
            basePrompt += " JLPT Level: " + level + ". Adapt content difficulty and vocabulary accordingly.";
        }

        // Add content type specific instructions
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
            case "reading":
                basePrompt += " Focus on reading comprehension with appropriate texts.";
                break;
            case "listening":
                basePrompt += " Focus on listening skills with transcription and comprehension.";
                break;
            default:
                return basePrompt + "Tự động phát hiện loại nội dung (grammar/kanji/vocabulary) và tạo nội dung phù hợp. " +
                       "Trả về JSON với format phù hợp cho loại nội dung được phát hiện.";
        }

        return basePrompt;
    }

    /**
     * Test method để verify prompt generation
     */
    public static void main(String[] args) {
        PromptBuilder pb = new PromptBuilder();
        System.out.println("=== TESTING AI CALL PROMPT ===");
        System.out.println("Vietnamese (vi):");
        System.out.println(pb.buildAICallPrompt("N5", "vi"));
        System.out.println("\nEnglish (en):");
        System.out.println(pb.buildAICallPrompt("N5", "en"));
        System.out.println("\nJapanese (ja):");
        System.out.println(pb.buildAICallPrompt("N5", "ja"));
    }

    /**
     * Helper method để lấy tên ngôn ngữ theo code
     */
    private String getLanguageName(String languageCode) {
        switch (languageCode.toLowerCase()) {
            case "vi":
                return "ベトナム語";
            case "en":
                return "英語";
            case "ja":
                return "日本語";
            default:
                return "ベトナム語"; // Default to Vietnamese
        }
    }

    /**
     * Helper method để lấy ví dụ giải thích theo ngôn ngữ
     */
    private String getExampleExplanation(String languageCode) {
        switch (languageCode.toLowerCase()) {
            case "vi":
                return "Dùng 「が」 thay vì 「を」, thêm 「です」 để làm cho câu lịch sự";
            case "en":
                return "Use 「が」 instead of 「を」, add 「です」 to make it polite";
            case "ja":
                return "「を」ではなく「が」を使い、「です」で丁寧文にします";
            default:
                return "Dùng 「が」 thay vì 「を」, thêm 「です」 để làm cho câu lịch sự"; // Default to Vietnamese
        }
    }

    /**
     * Helper method để lấy label "Original" theo ngôn ngữ
     */
    private String getOriginalLabel(String languageCode) {
        switch (languageCode.toLowerCase()) {
            case "vi":
                return "Gốc";
            case "en":
                return "Original";
            case "ja":
                return "元の文";
            default:
                return "Gốc"; // Default to Vietnamese
        }
    }

    /**
     * Helper method để lấy label "Corrected" theo ngôn ngữ
     */
    private String getCorrectedLabel(String languageCode) {
        switch (languageCode.toLowerCase()) {
            case "vi":
                return "Đã sửa";
            case "en":
                return "Corrected";
            case "ja":
                return "修正文";
            default:
                return "Đã sửa"; // Default to Vietnamese
        }
    }

    /**
     * Helper method để lấy label "Grammar fix" theo ngôn ngữ
     */
    private String getGrammarFixLabel(String languageCode) {
        switch (languageCode.toLowerCase()) {
            case "vi":
                return "Sửa ngữ pháp";
            case "en":
                return "Grammar fix";
            case "ja":
                return "文法修正";
            default:
                return "Sửa ngữ pháp"; // Default to Vietnamese
        }
    }

}
