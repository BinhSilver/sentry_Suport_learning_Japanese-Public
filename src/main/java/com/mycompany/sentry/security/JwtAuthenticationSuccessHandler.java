package com.mycompany.sentry.security;

import com.mycompany.sentry.service.UserTokenService;
import com.mycompany.sentry.util.JwtUtil;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;

@Component
public class JwtAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final JwtUtil jwtUtil;
    private final UserTokenService userTokenService;

    public JwtAuthenticationSuccessHandler(JwtUtil jwtUtil, UserTokenService userTokenService) {
        this.jwtUtil = jwtUtil;
        this.userTokenService = userTokenService;
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) throws IOException {

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        
        try {
            // 🔒 JwtUtil.generateAccessToken() sẽ kiểm tra lock account
            // Nếu account bị lock → throw IllegalStateException
            String jwt = jwtUtil.generateAccessToken(userDetails);

            try {
                userTokenService.saveToken(
                        userDetails.getUser(),
                        jwt,
                        null,
                        getClientIpAddress(request),
                        LocalDateTime.now().plusSeconds(jwtUtil.getExpirationTime() / 1000)
                );
            } catch (Exception e) {
                // Continue even if token save fails
            }

            response.addCookie(createJwtCookie(jwt));
            response.sendRedirect("/");
            
        } catch (IllegalStateException e) {
            // Account bị lock, disabled, hoặc expired
            // Redirect về login với error message
            response.sendRedirect("/login?error=account_locked");
        } catch (Exception e) {
            // Lỗi khác
            response.sendRedirect("/login?error=true");
        }
    }

    private Cookie createJwtCookie(String token) {
        Cookie cookie = new Cookie("JWT_TOKEN", token);
        cookie.setHttpOnly(true);
        cookie.setSecure(false);
        cookie.setPath("/");
        cookie.setMaxAge((int) (jwtUtil.getExpirationTime() / 1000));
        return cookie;
    }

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

