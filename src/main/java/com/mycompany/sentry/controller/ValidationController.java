package com.mycompany.sentry.controller;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.service.UserService;
import com.mycompany.sentry.validation.EmailValidator;
import com.mycompany.sentry.validation.PasswordPolicyUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Controller xử lý validation realtime cho form đăng ký
 */
@RestController
@RequestMapping("/api/validation")
public class ValidationController {

    @Autowired
    private UserService userService;

    /**
     * Kiểm tra email đã tồn tại chưa và validate format
     * GET /api/validation/check-email?email=test@gmail.com
     *
     * @param email Email cần kiểm tra
     * @return JSON {exists: true/false, valid: true/false, message: "..."}
     */
    @GetMapping("/check-email")
    public ResponseEntity<Map<String, Object>> checkEmail(@RequestParam String email) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Validate email format cơ bản
            if (email == null || email.trim().isEmpty()) {
                response.put("exists", false);
                response.put("valid", false);
                response.put("message", AppConstants.MSG_VALIDATION_EMAIL_EMPTY);
                return ResponseEntity.badRequest().body(response);
            }

            String trimmedEmail = email.trim();

            // Validate email format bằng EmailValidator
            String validationError = EmailValidator.validateEmail(trimmedEmail);
            if (validationError != null) {
                response.put("exists", false);
                response.put("valid", false);
                response.put("message", validationError);
                return ResponseEntity.badRequest().body(response);
            }

            // Email đã hợp lệ về format, kiểm tra xem có tồn tại trong database không
            boolean exists = userService.findByEmail(trimmedEmail).isPresent();

            response.put("exists", exists);
            // Email hợp lệ về format
            response.put("valid", true);

            if (exists) {
                response.put("message", AppConstants.MSG_VALIDATION_EMAIL_EXISTS);
            } else {
                response.put("message", AppConstants.MSG_VALIDATION_EMAIL_AVAILABLE);
            }

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("exists", false);
            response.put("valid", false);
            response.put("message", AppConstants.MSG_VALIDATION_EMAIL_CHECK_ERROR);
            return ResponseEntity.status(500).body(response);
        }
    }

    /**
     * Validate password strength
     * POST /api/validation/check-password
     *
     * @param request Request body containing password
     * @return JSON {valid: true/false, strength: "weak/medium/strong", message: "..."}
     */
    @PostMapping("/check-password")
    public ResponseEntity<Map<String, Object>> checkPassword(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        String password = request.get("password");

        String validationError = PasswordPolicyUtil.validateCoreRules(password);
        if (validationError != null) {
            response.put("valid", false);
            response.put("strength", AppConstants.PASSWORD_STRENGTH_WEAK);
            response.put("message", validationError);
            return ResponseEntity.ok(response);
        }

        int strengthScore = PasswordPolicyUtil.calculateStrengthScore(password);
        String strengthLevel;
        String message;

        if (strengthScore < AppConstants.PASSWORD_STRENGTH_MEDIUM_THRESHOLD) {
            strengthLevel = AppConstants.PASSWORD_STRENGTH_MEDIUM;
            message = AppConstants.MSG_VALIDATION_PASSWORD_MEDIUM;
        } else {
            strengthLevel = AppConstants.PASSWORD_STRENGTH_STRONG;
            message = AppConstants.MSG_VALIDATION_PASSWORD_STRONG;
        }

        response.put("valid", true);
        response.put("strength", strengthLevel);
        response.put("message", message);

        return ResponseEntity.ok(response);
    }
}

