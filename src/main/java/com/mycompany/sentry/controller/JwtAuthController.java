package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.AuthRequest;
import com.mycompany.sentry.dto.LoginResponse;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.security.CustomUserDetailsService;
import com.mycompany.sentry.service.UserTokenService;
import com.mycompany.sentry.util.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Controller xử lý JWT Authentication
 * - POST /auth/generateToken - Tạo access token và refresh token khi login
 * - POST /auth/refresh - Refresh access token từ refresh token
 */
@RestController
@RequestMapping("/auth")
public class JwtAuthController {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthController.class);

	private final AuthenticationManager authenticationManager;
	private final JwtUtil jwtUtil;
	private final UserTokenService userTokenService;
	private final CustomUserDetailsService userDetailsService;

	public JwtAuthController(
			AuthenticationManager authenticationManager,
			JwtUtil jwtUtil,
			UserTokenService userTokenService,
			CustomUserDetailsService userDetailsService) {
		this.authenticationManager = authenticationManager;
		this.jwtUtil = jwtUtil;
		this.userTokenService = userTokenService;
		this.userDetailsService = userDetailsService;
	}

	@GetMapping("/welcome")
	public ResponseEntity<String> welcome() {
		return ResponseEntity.ok("Welcome this endpoint is not secure");
	}

    /**
     * Tạo access token và refresh token khi đăng nhập
     * 
     * 🔒 BẢO MẬT: 
     * - Spring Security tự động kiểm tra lock account trong authentication
     * - JwtUtil.generateAccessToken() kiểm tra lại lock account (defense in depth)
     * - Nếu account bị lock → throw IllegalStateException → return 403
     * 
     * @param authRequest Request chứa username và password
     * @return LoginResponse với accessToken và refreshToken
     */
    @PostMapping(value = "/generateToken", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> generateToken(@RequestBody AuthRequest authRequest) {
        try {
            // Spring Security sẽ tự động kiểm tra lock account trong authentication
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(authRequest.getUsername(), authRequest.getPassword())
            );

            if (!authentication.isAuthenticated()) {
                return ResponseEntity.status(401).body(Map.of("error", "Authentication failed"));
            }

            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            
            // 🔒 JwtUtil.generateAccessToken() sẽ kiểm tra lock account và throw exception nếu bị lock
            String accessToken = jwtUtil.generateAccessToken(userDetails);
            String refreshToken = jwtUtil.generateRefreshToken(userDetails);

            // Lưu token vào database
            try {
                userTokenService.saveToken(
                        userDetails.getUser(),
                        accessToken,
                        null,
                        null,
                        LocalDateTime.now().plusSeconds(jwtUtil.getExpirationTime() / 1000)
                );
            } catch (Exception e) {
                logger.error("Lỗi khi lưu token vào database", e);
                // Vẫn trả về token cho client dù có lỗi lưu DB
            }

            // Tạo response
            LoginResponse response = LoginResponse.builder()
                    .accessToken(accessToken)
                    .refreshToken(refreshToken)
                    .tokenType("Bearer")
                    .expiresIn(jwtUtil.getExpirationTime() / 1000) // Convert to seconds
                    .userId(userDetails.getUser().getUserID())
                    .email(userDetails.getUsername())
                    .fullName(userDetails.getUser().getFullName())
                    .build();

            return ResponseEntity.ok(response);
            
        } catch (IllegalStateException e) {
            // Account bị lock, disabled, hoặc expired
            logger.warn("Không thể tạo token: {}", e.getMessage());
            return ResponseEntity.status(403).body(Map.of(
                    "error", "Account locked or disabled",
                    "message", e.getMessage()
            ));
        } catch (org.springframework.security.core.AuthenticationException e) {
            // Authentication failed (wrong password, account locked, etc.)
            logger.debug("Authentication failed: {}", e.getMessage());
            return ResponseEntity.status(401).body(Map.of(
                    "error", "Authentication failed",
                    "message", "Invalid credentials or account is locked"
            ));
        } catch (Exception e) {
            logger.error("Lỗi không mong đợi khi generate token", e);
            return ResponseEntity.status(500).body(Map.of("error", "Internal server error"));
        }
    }

    /**
     * Refresh access token từ refresh token
     * 
     * 🔒 BẢO MẬT:
     * - Validate refresh token (format, signature, expiration)
     * - Kiểm tra lock account TRƯỚC KHI tạo access token mới
     * - Nếu account bị lock → return 403
     * - Nếu refresh token hết hạn hoặc không hợp lệ → return 401
     * 
     * @param refreshTokenRequest Request chứa refreshToken
     * @return LoginResponse với accessToken mới và refreshToken mới (optional)
     */
    @PostMapping(value = "/refresh", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<?> refreshToken(@RequestBody Map<String, String> refreshTokenRequest) {
        try {
            String refreshToken = refreshTokenRequest.get("refreshToken");
            
            if (refreshToken == null || refreshToken.isEmpty()) {
                return ResponseEntity.status(400).body(Map.of("error", "Refresh token is required"));
            }

            // 1. Validate refresh token format, signature, expiration (sơ bộ)
            // ⚠️ Lưu ý: validateToken(token) KHÔNG kiểm tra lock account
            // Phải kiểm tra lock account ở bước sau với validateToken(token, userDetails)
            if (!jwtUtil.validateToken(refreshToken)) {
                logger.warn("Refresh token không hợp lệ hoặc đã hết hạn");
                return ResponseEntity.status(401).body(Map.of(
                        "error", "Invalid or expired refresh token"
                ));
            }

            // 2. Extract username từ refresh token
            String email = jwtUtil.extractUsername(refreshToken);
            
            // 3. Load user details từ database (LUÔN load mới để có trạng thái mới nhất)
            // Theo chuẩn OWASP: Phải load user status từ database mỗi lần validate
            CustomUserDetails userDetails = (CustomUserDetails) userDetailsService.loadUserByUsername(email);
            
            // 4. 🔒 Validate token với UserDetails - KIỂM TRA LOCK ACCOUNT (BẮT BUỘC!)
            // Theo chuẩn OWASP/OAuth2: Refresh token PHẢI bị vô hiệu ngay khi account bị lock
            // Không được chờ refresh token hết hạn
            if (!jwtUtil.validateToken(refreshToken, userDetails)) {
                logger.warn("Refresh token validation failed (OWASP/OAuth2): Account bị khóa cho user: {} - Refresh token bị vô hiệu ngay lập tức", email);
                return ResponseEntity.status(403).body(Map.of(
                        "error", "Account locked or disabled",
                        "message", "Your account has been locked. All tokens have been invalidated immediately per OWASP/OAuth2 security standards."
                ));
            }

            // 5. Kiểm tra refresh token có phải là refresh token không (claim type = "refresh")
            // Note: Có thể thêm logic kiểm tra claim "type" = "refresh" nếu cần

            // 6. 🔒 Tạo access token mới - JwtUtil sẽ kiểm tra lock account
            String newAccessToken = jwtUtil.generateAccessToken(userDetails);
            
            // 7. Tạo refresh token mới (optional - có thể giữ nguyên refresh token cũ)
            String newRefreshToken = jwtUtil.generateRefreshToken(userDetails);

            // 8. Lưu token mới vào database
            try {
                userTokenService.saveToken(
                        userDetails.getUser(),
                        newAccessToken,
                        null,
                        null,
                        LocalDateTime.now().plusSeconds(jwtUtil.getExpirationTime() / 1000)
                );
            } catch (Exception e) {
                logger.error("Lỗi khi lưu token vào database", e);
                // Vẫn trả về token cho client
            }

            // 9. Tạo response
            LoginResponse response = LoginResponse.builder()
                    .accessToken(newAccessToken)
                    .refreshToken(newRefreshToken)
                    .tokenType("Bearer")
                    .expiresIn(jwtUtil.getExpirationTime() / 1000)
                    .userId(userDetails.getUser().getUserID())
                    .email(userDetails.getUsername())
                    .fullName(userDetails.getUser().getFullName())
                    .build();

            return ResponseEntity.ok(response);
            
        } catch (IllegalStateException e) {
            // Account bị lock khi tạo token mới
            logger.warn("Không thể refresh token: {}", e.getMessage());
            return ResponseEntity.status(403).body(Map.of(
                    "error", "Account locked or disabled",
                    "message", e.getMessage()
            ));
        } catch (org.springframework.security.core.userdetails.UsernameNotFoundException e) {
            logger.warn("User không tồn tại khi refresh token");
            return ResponseEntity.status(401).body(Map.of(
                    "error", "Invalid refresh token",
                    "message", "User not found"
            ));
        } catch (Exception e) {
            logger.error("Lỗi không mong đợi khi refresh token", e);
            return ResponseEntity.status(500).body(Map.of("error", "Internal server error"));
        }
    }
}
