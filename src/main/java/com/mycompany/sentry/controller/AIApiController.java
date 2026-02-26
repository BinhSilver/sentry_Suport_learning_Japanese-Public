package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.AIContentRequest;
import com.mycompany.sentry.dto.AIRequest;
import com.mycompany.sentry.dto.AIResponse;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.service.AIService;
import com.mycompany.sentry.util.PremiumCheckUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@CrossOrigin(origins = "*")
public class AIApiController {

    @Autowired
    private AIService aiService;

    @PostMapping("/chat")
    public ResponseEntity<AIResponse> chat(
            @RequestBody AIRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        try {
            // AI Chat đã được mở khóa cho tất cả người dùng (kể cả chưa đăng nhập)
            AIResponse response = aiService.chat(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            AIResponse errorResponse = new AIResponse(null, false, "Lỗi server: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @PostMapping("/call")
    public ResponseEntity<AIResponse> call(
            @RequestBody AIRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        try {
            // ✅ Real-time check: AI Call là tính năng Premium
            if (userDetails != null) {
                User user = userDetails.getUser();
                if (!PremiumCheckUtil.isPremiumValid(user)) {
                    AIResponse errorResponse = new AIResponse(null, false, "Premium required for AI Call feature");
                    return ResponseEntity.status(403).body(errorResponse);
                }
            }

            AIResponse response = aiService.call(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            AIResponse errorResponse = new AIResponse(null, false, "Lỗi server: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @PostMapping("/generate-content")
    public ResponseEntity<AIResponse> generateContent(
            @RequestBody AIContentRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        try {
            // Kiểm tra authentication
            if (userDetails == null) {
                AIResponse errorResponse = new AIResponse(null, false, "Authentication required");
                return ResponseEntity.status(401).body(errorResponse);
            }
            
            User user = userDetails.getUser();
            
            // Admin luôn được phép (không cần premium)
            boolean isAdmin = user.getRoleID() != null && 
                             user.getRoleID().equals(com.mycompany.sentry.constant.AppConstants.ROLE_ADMIN);
            
            if (!isAdmin) {
                // ✅ Kiểm tra premium cho teacher: AI Generate Content yêu cầu premium
                if (!PremiumCheckUtil.isPremiumValid(user)) {
                    AIResponse errorResponse = new AIResponse(
                        null, 
                        false, 
                        "Premium subscription required for AI lesson generation feature"
                    );
                    return ResponseEntity.status(403).body(errorResponse);
                }
            }
            
            // Tiếp tục xử lý nếu có premium hoặc là admin
            AIResponse response = aiService.generateContent(request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            AIResponse errorResponse = new AIResponse(null, false, "Lỗi server: " + e.getMessage());
            return ResponseEntity.internalServerError().body(errorResponse);
        }
    }

    @GetMapping("/test")
    public ResponseEntity<String> test() {
        return ResponseEntity.ok("AI API is working!");
    }

    @GetMapping("/test-courses")
    public ResponseEntity<String> testCourses() {
        try {
            // Test lấy thông tin courses
            String coursesInfo = aiService.getCoursesInfoForTesting();
            return ResponseEntity.ok("Courses info: " + coursesInfo);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }

    @GetMapping("/test-call-prompt")
    public ResponseEntity<String> testCallPrompt(@RequestParam(defaultValue = "N5") String level, @RequestParam(defaultValue = "vi") String language) {
        try {
            // Test prompt của AI Call
            String callPrompt = aiService.getAICallPromptForTesting(level, language);
            return ResponseEntity.ok("AI Call Prompt for " + level + " (" + language + "):\n" + callPrompt);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }

    @GetMapping("/debug-call")
    public ResponseEntity<String> debugCall(@RequestParam(defaultValue = "日本語が好き") String message,
                                           @RequestParam(defaultValue = "N5") String level,
                                           @RequestParam(defaultValue = "vi") String language) {
        try {
            AIRequest request = new AIRequest(message, level, language);
            System.out.println("=== DEBUG CALL REQUEST ===");
            System.out.println("Message: " + request.getMessage());
            System.out.println("JLPT Level: " + request.getJlptLevel());
            System.out.println("Language: " + request.getLanguage());

            String prompt = aiService.getAICallPromptForTesting(level, language);
            System.out.println("Generated Prompt: " + prompt);

            return ResponseEntity.ok("Debug successful. Check server logs for details.");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error: " + e.getMessage());
        }
    }
}
