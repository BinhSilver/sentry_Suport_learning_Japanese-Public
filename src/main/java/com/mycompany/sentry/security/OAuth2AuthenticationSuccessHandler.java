package com.mycompany.sentry.security;

import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.entity.UserToken;
import com.mycompany.sentry.repository.UserRepository;
import com.mycompany.sentry.repository.UserTokenRepository;
import com.mycompany.sentry.util.JwtUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class OAuth2AuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserTokenRepository userTokenRepository;

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                      Authentication authentication) throws IOException, ServletException {

        OAuth2User oauth2User = (OAuth2User) authentication.getPrincipal();
        String email = oauth2User.getAttribute("email");

        System.out.println("=== GOOGLE LOGIN SUCCESS ===");
        System.out.println("Email: " + email);
        System.out.println("OAuth2User attributes: " + oauth2User.getAttributes());

        // Tìm user trong database
        User user = userRepository.findByEmail(email).orElse(null);
        if (user != null) {
            System.out.println("User found in database: " + user.getEmail());

            try {
                // Tạo JWT token sử dụng CustomUserDetails
                CustomUserDetails userDetails = new CustomUserDetails(user);
                
                // 🔒 JwtUtil.generateAccessToken() sẽ kiểm tra lock account
                // Nếu account bị lock → throw IllegalStateException
                String token = jwtUtil.generateAccessToken(userDetails);

                System.out.println("Generated JWT token: " + token.substring(0, 50) + "...");

                // Lưu token vào database
                UserToken userToken = new UserToken();
                userToken.setUser(user);
                userToken.setToken(token);
                userToken.setDeviceID("Google_OAuth"); // Identifier cho Google login
                userToken.setIpAddress(request.getRemoteAddr());
                userToken.setExpiresAt(java.time.LocalDateTime.now().plusSeconds(jwtUtil.getExpirationTime() / 1000));
                userToken.setIsRevoked(false);

                userTokenRepository.save(userToken);
                System.out.println("Token saved to database for user: " + user.getEmail());

                // Tạo cookie chứa JWT token
                Cookie jwtCookie = new Cookie("JWT_TOKEN", token);
                jwtCookie.setHttpOnly(true);
                jwtCookie.setPath("/");
                jwtCookie.setMaxAge(24 * 60 * 60); // 24 giờ
                jwtCookie.setSecure(false); // Set false for localhost, true for HTTPS
                response.addCookie(jwtCookie);

                System.out.println("Cookie set: " + jwtCookie.getName() + " = " + jwtCookie.getValue().substring(0, 50) + "...");
                
                // Redirect về trang chủ
                response.sendRedirect("/");
                
            } catch (IllegalStateException e) {
                // Account bị lock, disabled, hoặc expired
                System.out.println("Account bị khóa khi OAuth2 login: " + e.getMessage());
                response.sendRedirect("/login?error=account_locked");
            } catch (Exception e) {
                // Lỗi khác
                System.out.println("Lỗi khi tạo token cho OAuth2: " + e.getMessage());
                response.sendRedirect("/login?error=oauth2");
            }
        } else {
            System.out.println("User NOT found in database for email: " + email);
            response.sendRedirect("/login?error=oauth2");
        }
    }
}
