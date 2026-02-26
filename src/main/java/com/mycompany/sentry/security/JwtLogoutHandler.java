package com.mycompany.sentry.security;

import com.mycompany.sentry.repository.UserTokenRepository;
import com.mycompany.sentry.util.JwtUtil;
import com.mycompany.sentry.util.TokenExtractor;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

@Component
public class JwtLogoutHandler implements LogoutHandler {

    private final UserTokenRepository userTokenRepository;
    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;
    private final TokenExtractor tokenExtractor;

    public JwtLogoutHandler(
            UserTokenRepository userTokenRepository,
            JwtUtil jwtUtil,
            CustomUserDetailsService userDetailsService,
            TokenExtractor tokenExtractor) {
        this.userTokenRepository = userTokenRepository;
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
        this.tokenExtractor = tokenExtractor;
    }

    @Override
    public void logout(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) {

        Integer userId = getUserId(authentication, request);
        if (userId != null) {
            try {
                userTokenRepository.revokeAllUserTokens(userId);
            } catch (Exception e) {
                // Continue even if revoke fails
            }
        }

        clearJwtCookie(response);
    }

    private Integer getUserId(Authentication authentication, HttpServletRequest request) {
        if (authentication != null && authentication.getPrincipal() instanceof CustomUserDetails) {
            return ((CustomUserDetails) authentication.getPrincipal()).getUser().getUserID();
        }

        String token = tokenExtractor.extractToken(request);
        if (token != null && jwtUtil.validateToken(token)) {
            try {
                String email = jwtUtil.extractUsername(token);
                CustomUserDetails userDetails = (CustomUserDetails) userDetailsService.loadUserByUsername(email);
                return userDetails.getUser().getUserID();
            } catch (Exception e) {
                // Ignore
            }
        }
        return null;
    }

    private void clearJwtCookie(HttpServletResponse response) {
        Cookie cookie = new Cookie("JWT_TOKEN", "");
        cookie.setHttpOnly(true);
        cookie.setPath("/");
        cookie.setMaxAge(0);
        response.addCookie(cookie);
    }
}

