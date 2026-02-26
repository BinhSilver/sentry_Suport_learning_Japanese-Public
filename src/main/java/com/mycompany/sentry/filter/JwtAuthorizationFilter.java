package com.mycompany.sentry.filter;

import com.mycompany.sentry.repository.UserTokenRepository;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.security.CustomUserDetailsService;
import com.mycompany.sentry.util.JwtUtil;
import com.mycompany.sentry.util.TokenExtractor;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.time.LocalDateTime;

@Component
public class JwtAuthorizationFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthorizationFilter.class);

    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;
    private final UserTokenRepository userTokenRepository;
    private final TokenExtractor tokenExtractor;

    public JwtAuthorizationFilter(
            JwtUtil jwtUtil,
            CustomUserDetailsService userDetailsService,
            UserTokenRepository userTokenRepository,
            TokenExtractor tokenExtractor) {
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
        this.userTokenRepository = userTokenRepository;
        this.tokenExtractor = tokenExtractor;
    }

    /**
     * Filter xử lý JWT Authorization cho mọi request
     * 
     * 🔒 BẢO MẬT THEO CHUẨN OWASP/OAuth2:
     * - Kiểm tra lock account MỖI LẦN validate token
     * - Token còn hạn nhưng user bị lock → từ chối NGAY LẬP TỨC (không chờ hết hạn)
     * - Tuân thủ OWASP JWT Security Guidelines: Always validate user status on every request
     * - Tuân thủ OAuth2 Access Token Best Practices: Revoke tokens immediately when account is locked
     */
    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws IOException, jakarta.servlet.ServletException {
        
        String token = tokenExtractor.extractToken(request);
        if (token == null || token.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            // 1. Kiểm tra format, signature, expiration của token (không cần UserDetails)
            if (!jwtUtil.validateToken(token)) {
                // Token không hợp lệ hoặc đã hết hạn
                filterChain.doFilter(request, response);
                return;
            }

            // 2. Extract username từ token
            String email = jwtUtil.extractUsername(token);
            
            // 3. Load UserDetails từ database (LUÔN load mới để có trạng thái mới nhất)
            // Theo chuẩn OWASP: Phải load user status từ database mỗi lần validate
            // Đảm bảo nếu admin khóa tài khoản giữa chừng, token sẽ bị reject ngay
            CustomUserDetails userDetails = (CustomUserDetails) userDetailsService.loadUserByUsername(email);
            
            // 4. Kiểm tra token active trong database (optional - có thể bỏ qua nếu không cần)
            if (!isTokenActive(userDetails.getUser().getUserID())) {
                logger.debug("Token không active trong database cho user: {}", email);
                filterChain.doFilter(request, response);
                return;
            }
            
            // 5. 🔒 Validate token với UserDetails - KIỂM TRA LOCK ACCOUNT
            // Đây là bước QUAN TRỌNG NHẤT theo chuẩn OWASP/OAuth2
            // Nếu user bị lock SAU KHI token được tạo, token phải bị reject NGAY LẬP TỨC
            if (!jwtUtil.validateToken(token, userDetails)) {
                // Log chi tiết nếu tài khoản bị khóa
                if (!userDetails.isAccountNonLocked() || !userDetails.isEnabled()) {
                    logger.warn("Token bị reject: Tài khoản bị khóa hoặc chưa kích hoạt cho user: {} - Token còn hạn nhưng bị vô hiệu theo chuẩn OWASP", email);
                }
                // Không set authentication → Spring Security sẽ trả về 401/403
                filterChain.doFilter(request, response);
                return;
            }

            // 6. Token hợp lệ và account không bị lock → Set authentication
            setAuthentication(userDetails, request);
        } catch (io.jsonwebtoken.ExpiredJwtException e) {
            // Token đã hết hạn
            logger.debug("Token đã hết hạn: {}", e.getMessage());
            // Không set authentication → Spring Security sẽ trả về 401
        } catch (Exception e) {
            // Token invalid hoặc lỗi khác
            logger.debug("Token validation error: {}", e.getMessage());
        }

        filterChain.doFilter(request, response);
    }

    private boolean isTokenActive(Integer userId) {
        LocalDateTime now = LocalDateTime.now();
        return userTokenRepository.findActiveTokensByUser(userId, now)
                .stream()
                .anyMatch(ut -> !ut.getIsRevoked() && ut.getExpiresAt().isAfter(now));
    }

    private void setAuthentication(CustomUserDetails userDetails, HttpServletRequest request) {
        UsernamePasswordAuthenticationToken authentication = 
            new UsernamePasswordAuthenticationToken(
                userDetails, 
                null, 
                userDetails.getAuthorities()
            );
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}

