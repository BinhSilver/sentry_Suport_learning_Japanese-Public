package com.mycompany.sentry.config;

import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.security.CustomUserDetailsService;
import com.mycompany.sentry.util.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * Interceptor để xác thực JWT token khi WebSocket handshake
 * 
 * 🔒 BẢO MẬT THEO CHUẨN OWASP/OAuth2:
 * - Kiểm tra lock account TRƯỚC KHI cho phép WebSocket connection
 * - Token còn hạn nhưng user bị lock → từ chối connection ngay lập tức
 * - Tuân thủ OWASP JWT Security Guidelines: Always validate user status
 */
@Component
public class WebSocketAuthInterceptor implements HandshakeInterceptor {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketAuthInterceptor.class);

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private CustomUserDetailsService userDetailsService;

    @Override
    public boolean beforeHandshake(@NonNull ServerHttpRequest request, @NonNull ServerHttpResponse response,
                                    @NonNull WebSocketHandler wsHandler, @NonNull Map<String, Object> attributes) throws Exception {
        
        if (request instanceof ServletServerHttpRequest) {
            ServletServerHttpRequest servletRequest = (ServletServerHttpRequest) request;
            
            String token = null;
            
            // Ưu tiên đọc token từ cookie (HttpOnly cookie)
            var cookies = servletRequest.getServletRequest().getCookies();
            if (cookies != null) {
                for (var cookie : cookies) {
                    if ("JWT_TOKEN".equals(cookie.getName())) {
                        token = cookie.getValue();
                        break;
                    }
                }
            }
            
            // Fallback: Try to extract token from query parameter
            if (token == null || token.isEmpty()) {
                token = servletRequest.getServletRequest().getParameter("token");
            }
            
            // Validate token format, signature, expiration
            if (token != null && jwtUtil.validateToken(token)) {
                try {
                    // Extract username từ token
                    String username = jwtUtil.extractUsername(token);
                    
                    // 🔒 Load UserDetails và kiểm tra lock account
                    // Theo chuẩn OWASP: Phải kiểm tra user status mỗi lần validate token
                    CustomUserDetails userDetails = (CustomUserDetails) userDetailsService.loadUserByUsername(username);
                    
                    // 🔒 Validate token với UserDetails - kiểm tra lock account
                    if (!jwtUtil.validateToken(token, userDetails)) {
                        logger.warn("WebSocket connection bị từ chối: Token không hợp lệ hoặc tài khoản bị khóa cho user: {}", username);
                        return false;
                    }
                    
                    // Token hợp lệ và account không bị lock
                    attributes.put("username", username);
                    attributes.put("token", token);
                    return true;
                    
                } catch (Exception e) {
                    logger.debug("Lỗi khi validate token cho WebSocket: {}", e.getMessage());
                    return false;
                }
            }
        }
        
        return false;
    }

    @Override
    public void afterHandshake(@NonNull ServerHttpRequest request, @NonNull ServerHttpResponse response,
                                @NonNull WebSocketHandler wsHandler, @Nullable Exception exception) {
        // No-op
    }
}
