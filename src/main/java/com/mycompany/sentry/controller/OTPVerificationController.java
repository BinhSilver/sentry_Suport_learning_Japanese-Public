package com.mycompany.sentry.controller;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.service.OTPService;
import com.mycompany.sentry.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Controller xử lý xác thực OTP
 */
@RestController
@RequestMapping("/otp")
public class OTPVerificationController {

    @Autowired
    private OTPService otpService;

    @Autowired
    private UserService userService;

    /**
     * Xác thực OTP
     * POST /otp/verify
     */
    @PostMapping("/verify")
    public ResponseEntity<Map<String, Object>> verifyOTP(
            @RequestParam String email,
            @RequestParam String otp) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Xác thực OTP
            boolean isValid = otpService.verifyOTP(email, otp);

            if (!isValid) {
                response.put("success", false);
                response.put("message", AppConstants.MSG_OTP_VERIFY_INVALID);
                return ResponseEntity.badRequest().body(response);
            }

            // OTP hợp lệ - kích hoạt user (xử lý cả đăng ký mới và user chưa active)
            try {
                userService.createUserAfterOTPVerification(email);
                response.put("success", true);
                response.put("message", AppConstants.MSG_OTP_VERIFY_SUCCESS);
                return ResponseEntity.ok(response);
            } catch (RuntimeException e) {
                // Xử lý các trường hợp lỗi: user không tồn tại, đã active, etc.
                response.put("success", false);
                response.put("message", e.getMessage());
                return ResponseEntity.badRequest().body(response);
            }

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", AppConstants.MSG_OTP_VERIFY_ERROR + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    /**
     * Gửi lại mã OTP
     * POST /otp/resend
     */
    @PostMapping("/resend")
    public ResponseEntity<Map<String, Object>> resendOTP(@RequestParam String email) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Kiểm tra user có tồn tại không
            if (!userService.findByEmail(email).isPresent()) {
                response.put("success", false);
                response.put("message", AppConstants.MSG_OTP_RESEND_EMAIL_NOT_FOUND);
                return ResponseEntity.badRequest().body(response);
            }

            // Kiểm tra user đã active chưa (nếu đã active thì không cần gửi OTP)
            if (userService.isUserActive(email)) {
                response.put("success", false);
                response.put("message", AppConstants.MSG_OTP_RESEND_ALREADY_ACTIVE);
                return ResponseEntity.badRequest().body(response);
            }

            // User tồn tại và chưa active - gửi lại OTP
            // Tạo và gửi OTP mới bất đồng bộ (không chặn request)
            String otpCode = otpService.generateAndSaveOTP(email);
            otpService.sendOTPByEmailAsync(email, otpCode);

            // Trả về thành công ngay lập tức (email đang được gửi bất đồng bộ)
            response.put("success", true);
            response.put("message", AppConstants.MSG_OTP_RESEND_SUCCESS);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", AppConstants.MSG_OTP_VERIFY_ERROR + e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }
}

