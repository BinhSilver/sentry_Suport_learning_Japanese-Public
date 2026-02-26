package com.mycompany.sentry.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mycompany.sentry.dto.LoginRequest;
import com.mycompany.sentry.dto.LoginResponse;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.service.UserTokenService;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Filter xử lý đăng nhập và tạo JWT token
 * Endpoint: POST /api/auth/login
 */
public class JwtAuthenticationFilter extends UsernamePasswordAuthenticationFilter {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UserTokenService userTokenService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public JwtAuthenticationFilter(
            AuthenticationManager authenticationManager,
            JwtUtil jwtUtil,
            UserTokenService userTokenService) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.userTokenService = userTokenService;
        // Đặt endpoint đăng nhập
        this.setFilterProcessesUrl("/api/auth/login");
    }

    /**
     * Thử xác thực user từ request
     */
    @Override
    public Authentication attemptAuthentication(HttpServletRequest request, HttpServletResponse response)
            throws AuthenticationException {
        try {
            // Đọc email và password từ request body
            LoginRequest loginRequest = objectMapper.readValue(request.getInputStream(), LoginRequest.class);
            
            String email = loginRequest.getEmail();
            String password = loginRequest.getPassword();

            // Lưu loginRequest vào request attribute để dùng sau
            request.setAttribute("loginRequest", loginRequest);

            // Tạo authentication token
            UsernamePasswordAuthenticationToken authToken = 
                new UsernamePasswordAuthenticationToken(email, password);

            // Xác thực với AuthenticationManager
            return authenticationManager.authenticate(authToken);
            
        } catch (IOException e) {
            throw new RuntimeException("Lỗi đọc request body", e);
        }
    }

    /**
     * Xử lý khi đăng nhập thành công: tạo JWT và lưu vào database
     */
    @Override
    protected void successfulAuthentication(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain,
            Authentication authResult) throws IOException {
        
        System.out.println("=== successfulAuthentication() được gọi ===");
        
        CustomUserDetails userDetails = (CustomUserDetails) authResult.getPrincipal();
        User user = userDetails.getUser();
        
        System.out.println("User authenticated: " + user.getUserID() + " - " + user.getEmail());

        try {
            // 🔒 Generate access token và refresh token
            // JwtUtil sẽ kiểm tra lock account và throw IllegalStateException nếu bị lock
            String accessToken = jwtUtil.generateAccessToken(userDetails);
            String refreshToken = jwtUtil.generateRefreshToken(userDetails);
            
            System.out.println("Tokens generated:");
            System.out.println("  - AccessToken length: " + accessToken.length());
            System.out.println("  - RefreshToken length: " + refreshToken.length());
        
        // Lấy thông tin từ request attribute (đã lưu trong attemptAuthentication)
        LoginRequest loginRequest = (LoginRequest) request.getAttribute("loginRequest");
        if (loginRequest == null) {
            loginRequest = new LoginRequest();
        }
        
        String deviceID = loginRequest.getDeviceID() != null && !loginRequest.getDeviceID().isEmpty() ? 
            loginRequest.getDeviceID() : UUID.randomUUID().toString();
        String ipAddress = getClientIpAddress(request);

        // Tính thời gian hết hạn
        LocalDateTime expiresAt = LocalDateTime.now()
            .plusSeconds(jwtUtil.getExpirationTime() / 1000);

        // LƯU TOKEN VÀO DATABASE - Sử dụng Service để đảm bảo transaction hoạt động
        try {
            System.out.println("Bắt đầu lưu token vào database...");
            userTokenService.saveToken(user, accessToken, deviceID, ipAddress, expiresAt);
            System.out.println("Token đã được lưu thành công!");
        } catch (Exception e) {
            System.err.println("✗ Lỗi khi lưu token vào database trong filter: " + e.getMessage());
            e.printStackTrace();
            // Vẫn trả về token cho client dù có lỗi lưu DB
        }

        // Tạo response
        LoginResponse loginResponse = LoginResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getExpirationTime() / 1000) // Convert to seconds
                .userId(user.getUserID())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .build();

            // Gửi response về client
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setStatus(HttpServletResponse.SC_OK);
            objectMapper.writeValue(response.getOutputStream(), loginResponse);
            
        } catch (IllegalStateException e) {
            // Account bị lock, disabled, hoặc expired
            System.err.println("✗ Không thể tạo token: " + e.getMessage());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Account locked or disabled");
            errorResponse.put("message", e.getMessage());
            errorResponse.put("status", 403);
            
            objectMapper.writeValue(response.getOutputStream(), errorResponse);
        } catch (Exception e) {
            // Lỗi khác
            System.err.println("✗ Lỗi không mong đợi khi tạo token: " + e.getMessage());
            e.printStackTrace();
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "Internal server error");
            errorResponse.put("status", 500);
            
            objectMapper.writeValue(response.getOutputStream(), errorResponse);
        }
    }

    /**
     * Xử lý khi đăng nhập thất bại
     */
    @Override
    protected void unsuccessfulAuthentication(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException failed) throws IOException {
        
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        
        // Tạo error response
        ObjectMapper mapper = new ObjectMapper();
        java.util.Map<String, Object> errorResponse = new java.util.HashMap<>();
        errorResponse.put("error", "Unauthorized");
        errorResponse.put("message", "Email hoặc mật khẩu không đúng");
        errorResponse.put("status", 401);
        
        mapper.writeValue(response.getOutputStream(), errorResponse);
    }

    /**
     * Lấy IP address của client
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        return request.getRemoteAddr();
    }
}

