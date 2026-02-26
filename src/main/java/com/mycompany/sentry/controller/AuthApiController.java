package com.mycompany.sentry.controller;

import com.mycompany.sentry.repository.UserTokenRepository;
import com.mycompany.sentry.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * REST API Controller cho JWT Authentication
 * Endpoint đăng nhập: POST /api/auth/login (được xử lý bởi JwtAuthenticationFilter)
 */
@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    @Autowired
    private UserTokenRepository userTokenRepository;

    /**
     * Test endpoint để kiểm tra JWT token có hoạt động không
     * GET /api/auth/me
     * Header: Authorization: Bearer <token>
     */
    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> getCurrentUser(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        
        if (userDetails == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Unauthorized");
            error.put("message", "Token không hợp lệ hoặc đã hết hạn");
            return ResponseEntity.status(401).body(error);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("userId", userDetails.getUser().getUserID());
        response.put("email", userDetails.getUser().getEmail());
        response.put("fullName", userDetails.getUser().getFullName());
        response.put("roleID", userDetails.getUser().getRoleID());
        response.put("authorities", userDetails.getAuthorities());
        
        return ResponseEntity.ok(response);
    }

    /**
     * Logout - Revoke token hiện tại
     * POST /api/auth/logout
     * Header: Authorization: Bearer <token>
     */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        
        if (userDetails == null || authHeader == null || !authHeader.startsWith("Bearer ")) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Unauthorized");
            error.put("message", "Token không hợp lệ");
            return ResponseEntity.status(401).body(error);
        }

        // Tìm và revoke token trong database
        // Tìm token active của user và revoke
        LocalDateTime now = LocalDateTime.now();
        userTokenRepository.findActiveTokensByUser(userDetails.getUser().getUserID(), now)
                .stream()
                .filter(ut -> !ut.getIsRevoked() && ut.getExpiresAt().isAfter(now))
                .forEach(ut -> {
                    ut.setIsRevoked(true);
                    userTokenRepository.save(ut);
                });

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Đăng xuất thành công");
        response.put("success", true);
        
        return ResponseEntity.ok(response);
    }

    /**
     * Revoke tất cả token của user
     * POST /api/auth/logout-all
     * Header: Authorization: Bearer <token>
     */
    @PostMapping("/logout-all")
    public ResponseEntity<Map<String, Object>> logoutAll(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        
        if (userDetails == null) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Unauthorized");
            error.put("message", "Token không hợp lệ");
            return ResponseEntity.status(401).body(error);
        }

        // Revoke tất cả token của user
        userTokenRepository.revokeAllUserTokens(userDetails.getUser().getUserID());

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Đã đăng xuất khỏi tất cả thiết bị");
        response.put("success", true);
        
        return ResponseEntity.ok(response);
    }
}

