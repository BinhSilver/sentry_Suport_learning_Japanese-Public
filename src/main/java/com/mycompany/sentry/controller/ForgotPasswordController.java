package com.mycompany.sentry.controller;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.dto.ChangePasswordRequest;
import com.mycompany.sentry.dto.VerifyEmailRequest;
import com.mycompany.sentry.dto.VerifyOtpRequest;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.service.ForgotPasswordService;
import com.mycompany.sentry.service.ForgotPasswordService.VerificationResult;
import com.mycompany.sentry.service.OTPService;
import com.mycompany.sentry.service.UserService;
import com.mycompany.sentry.validation.EmailValidator;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/forgot-password")
public class ForgotPasswordController {

    private final UserService userService;

    private final ForgotPasswordService forgotPasswordService;

    private final OTPService otpService;

    public ForgotPasswordController(UserService userService,
                                    ForgotPasswordService forgotPasswordService,
                                    OTPService otpService) {
        this.userService = userService;
        this.forgotPasswordService = forgotPasswordService;
        this.otpService = otpService;
    }

    /**
     * Bước 1: Nhận email và gửi OTP nếu user tồn tại
     */
    @PostMapping("/verify")
    public ResponseEntity<Map<String, Object>> requestForgotPassword(
            @Valid @RequestBody VerifyEmailRequest body,
            BindingResult bindingResult) {
        Map<String, Object> res = new HashMap<>();
        
        // Kiểm tra validation errors
        if (bindingResult.hasErrors()) {
            String errorMessage = bindingResult.getAllErrors().get(0).getDefaultMessage();
            res.put("success", false);
            res.put("message", errorMessage != null ? errorMessage : AppConstants.MSG_FP_EMAIL_INVALID_FORMAT);
            return ResponseEntity.badRequest().body(res);
        }

        String email = body != null ? body.getEmail() : null;
        if (email == null || email.isBlank()) {
            res.put("success", false);
            res.put("message", AppConstants.MSG_FP_EMAIL_REQUIRED);
            return ResponseEntity.badRequest().body(res);
        }

        String trimmedEmail = email.trim();
        String emailValidation = EmailValidator.validateEmail(trimmedEmail);
        if (emailValidation != null) {
            res.put("success", false);
            res.put("message", emailValidation);
            return ResponseEntity.badRequest().body(res);
        }

        Optional<User> userOpt = userService.findByEmail(trimmedEmail);
        if (userOpt.isEmpty()) {
            res.put("success", false);
            res.put("message", AppConstants.MSG_FP_EMAIL_NOT_FOUND);
            return ResponseEntity.status(404).body(res);
        }

        User targetUser = userOpt.get();
        if (Boolean.TRUE.equals(targetUser.getIsBan())) {
            res.put("success", false);
            res.put("message", AppConstants.MSG_FP_ACCOUNT_BANNED);
            return ResponseEntity.status(403).body(res);
        }

        Boolean isActive = targetUser.getIsActive();
        if (isActive == null || !isActive) {
            res.put("success", false);
            res.put("message", AppConstants.MSG_FP_ACCOUNT_INACTIVE);
            return ResponseEntity.status(409).body(res);
        }

        String otp = forgotPasswordService.createOrReplaceToken(trimmedEmail);
        if (otp == null) {
            res.put("success", false);
            res.put("message", AppConstants.MSG_FP_SERVER_ERROR);
            return ResponseEntity.internalServerError().body(res);
        }
        if (otp.isEmpty()) {
            res.put("success", false);
            res.put("message", AppConstants.MSG_FP_RATE_LIMIT);
            return ResponseEntity.status(AppConstants.HTTP_STATUS_TOO_MANY_REQUESTS).body(res);
        }

        boolean sent = otpService.sendForgotPasswordOTPByEmail(trimmedEmail, otp);
        if (sent) {
            res.put("success", true);
            res.put("message", String.format(AppConstants.MSG_FP_EMAIL_SENT_MASKED, maskEmail(trimmedEmail)));
            res.put("maskedEmail", maskEmail(trimmedEmail));
            res.put("expiresIn", AppConstants.OTP_EXPIRY_MINUTES * 60);
            res.put("cooldownSeconds", 60);
            res.put("step", "OTP");
            return ResponseEntity.ok(res);
        }

        res.put("success", false);
        res.put("message", AppConstants.MSG_FP_SERVER_ERROR);
        return ResponseEntity.internalServerError().body(res);
    }

    /**
     * Bước 2: Xác minh OTP với email
     */
    @PostMapping("/verify-otp")
    public ResponseEntity<Map<String, Object>> verifyOtp(@RequestBody VerifyOtpRequest body) {
        Map<String, Object> res = new HashMap<>();
        String email = body != null ? sanitize(body.getEmail()) : null;
        String otp = body != null ? sanitize(body.getOtp()) : null;
        if (email == null || email.isBlank()) {
            res.put("success", false);
            res.put("message", AppConstants.MSG_FP_EMAIL_REQUIRED);
            return ResponseEntity.badRequest().body(res);
        }
        if (otp == null || otp.isBlank()) {
            res.put("success", false);
            res.put("message", AppConstants.MSG_FP_OTP_INVALID);
            return ResponseEntity.badRequest().body(res);
        }
        if (!otp.matches("\\d{" + AppConstants.OTP_LENGTH + "}")) {
            res.put("success", false);
            res.put("message", AppConstants.MSG_FP_OTP_INVALID);
            return ResponseEntity.badRequest().body(res);
        }

        VerificationResult result = forgotPasswordService.verifyOtp(email, otp);
        if (result == VerificationResult.VALID) {
            res.put("success", true);
            res.put("message", AppConstants.MSG_FP_OTP_VERIFIED);
            res.put("step", "RESET");
            return ResponseEntity.ok(res);
        }
        if (result == VerificationResult.EXPIRED) {
            // Xóa token hết hạn để cho phép tạo lại
            forgotPasswordService.deleteToken(email);
            res.put("success", false);
            res.put("message", AppConstants.MSG_FP_OTP_EXPIRED);
            return ResponseEntity.badRequest().body(res);
        }
        res.put("success", false);
        res.put("message", AppConstants.MSG_FP_OTP_INVALID);
        return ResponseEntity.badRequest().body(res);
    }

    /**
     * Bước 3: Đổi mật khẩu sau khi OTP hợp lệ
     */
    @PostMapping("/change-password")
    public ResponseEntity<Map<String, Object>> changePassword(
            @Valid @RequestBody ChangePasswordRequest body,
            BindingResult bindingResult
    ) {
        Map<String, Object> res = new HashMap<>();

        if (bindingResult.hasErrors()) {
            String errorMessage = bindingResult.getAllErrors().get(0).getDefaultMessage();
            res.put("success", false);
            res.put("message", errorMessage);
            return ResponseEntity.badRequest().body(res);
        }

        String email = body != null ? body.getEmail() : null;
        if (email == null || email.isBlank()) {
            res.put("success", false);
            res.put("message", AppConstants.MSG_FP_EMAIL_NOT_FOUND);
            return ResponseEntity.badRequest().body(res);
        }
        if (userService.findByEmail(email).isEmpty()) {
            res.put("success", false);
            res.put("message", AppConstants.MSG_FP_EMAIL_NOT_FOUND);
            return ResponseEntity.badRequest().body(res);
        }

        // Đảm bảo còn token hợp lệ (an toàn hơn ngay cả khi đã verify ở bước 2)
        VerificationResult result = forgotPasswordService.verifyOtp(email, body.getOtp() != null ? body.getOtp() : "");
        if (result == VerificationResult.EXPIRED) {
            forgotPasswordService.deleteToken(email);
            res.put("success", false);
            res.put("message", AppConstants.MSG_FP_OTP_EXPIRED);
            return ResponseEntity.badRequest().body(res);
        }
        if (result == VerificationResult.INVALID) {
            res.put("success", false);
            res.put("message", AppConstants.MSG_FP_OTP_INVALID);
            return ResponseEntity.badRequest().body(res);
        }

        try {
            boolean updated = userService.changePassword(email, body.getNewPassword());
            if (updated) {
                // Tiêu thụ token sau khi đổi mật khẩu thành công
                forgotPasswordService.deleteToken(email);
                res.put("success", true);
                res.put("message", AppConstants.MSG_FP_CHANGED);
                return ResponseEntity.ok(res);
            }
        } catch (RuntimeException e) {
            // Xử lý trường hợp mật khẩu mới giống mật khẩu cũ
            res.put("success", false);
            res.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(res);
        }

        res.put("success", false);
        res.put("message", AppConstants.MSG_FP_CHANGE_FAILED);
        return ResponseEntity.status(500).body(res);
    }

    private String sanitize(String value) {
        return value == null ? null : value.trim();
    }

    private String maskEmail(String email) {
        if (email == null) {
            return "";
        }
        int atIndex = email.indexOf('@');
        if (atIndex <= 1) {
            return "***" + email.substring(Math.max(0, atIndex));
        }
        String local = email.substring(0, atIndex);
        String domain = email.substring(atIndex);
        char first = local.charAt(0);
        char last = local.charAt(local.length() - 1);
        return first + "***" + last + domain;
    }
}


