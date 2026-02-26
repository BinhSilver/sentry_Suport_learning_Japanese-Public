package com.mycompany.sentry.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SecurityException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * JWT Utility Service - Production-ready implementation với đầy đủ kiểm tra Lock Account
 * 
 * Tuân thủ best practices cho JWT trong Spring Boot 3 với jjwt 0.11+:
 * - Secret key được đọc từ application.properties (không hard-code)
 * - Secret key phải là Base64 encoded, độ dài tối thiểu 256-bit (32 bytes) cho HS256
 * - Thời gian hết hạn có thể cấu hình từ application.properties
 * - Thread-safe và stateless design
 * - Error handling chi tiết với logging
 * 
 * 🔒 BẢO MẬT LOCK ACCOUNT:
 * - KHÔNG tạo token nếu tài khoản bị khóa (locked), disabled, hoặc inactive
 * - REJECT token ngay lập tức nếu tài khoản bị khóa sau khi token được tạo
 * - Kiểm tra đầy đủ: isAccountNonLocked(), isEnabled(), isAccountNonExpired(), isCredentialsNonExpired()
 * 
 * @author Sentry Team
 * @version 3.0 - Enhanced with Lock Account Security
 */
@Component
public class JwtUtil {

    private static final Logger logger = LoggerFactory.getLogger(JwtUtil.class);
    
    // Minimum key length for HS256: 256 bits = 32 bytes
    private static final int MIN_SECRET_KEY_LENGTH = 32;

    /**
     * JWT Secret Key (Base64 encoded)
     * 
     * Tại sao dùng Base64?
     * - Secret key thường là binary data (byte array)
     * - Base64 encoding cho phép lưu trữ an toàn trong text files (application.properties)
     * - Tránh vấn đề encoding khi copy/paste giữa các hệ thống
     * - Dễ quản lý và rotate secret key trong production
     * 
     * Cách tạo secret key mới:
     *   KeyGenerator keyGen = KeyGenerator.getInstance("HmacSHA256");
     *   keyGen.init(256);
     *   SecretKey key = keyGen.generateKey();
     *   String base64Key = Base64.getEncoder().encodeToString(key.getEncoded());
     */
    @Value("${jwt.secret}")
    private String secret;

    /**
     * Thời gian hết hạn của access token (milliseconds)
     * Mặc định: 30 phút (1800000 ms)
     * Có thể override trong application.properties: jwt.expiration=1800000
     */
    @Value("${jwt.expiration:1800000}")
    private long expirationTime;

    /**
     * Thời gian hết hạn của refresh token (milliseconds)
     * Mặc định: 7 ngày (604800000 ms)
     * Có thể override trong application.properties: jwt.refresh-expiration=604800000
     */
    @Value("${jwt.refresh-expiration:604800000}")
    private long refreshExpirationTime;

    /**
     * Lấy SecretKey từ Base64 encoded string
     * 
     * @return SecretKey object để sign/verify JWT
     * @throws IllegalArgumentException nếu secret key không hợp lệ (quá ngắn hoặc không phải Base64)
     */
    private SecretKey getSecretKey() {
        try {
            byte[] keyBytes = Decoders.BASE64.decode(secret);
            
            // Validate key length: phải có ít nhất 256 bits (32 bytes) cho HS256
            if (keyBytes.length < MIN_SECRET_KEY_LENGTH) {
                throw new IllegalArgumentException(
                    String.format("JWT secret key phải có ít nhất %d bytes (256 bits) cho HS256. " +
                                "Hiện tại: %d bytes. Vui lòng tạo secret key mới.", 
                                MIN_SECRET_KEY_LENGTH, keyBytes.length)
                );
            }
            
            return Keys.hmacShaKeyFor(keyBytes);
        } catch (IllegalArgumentException e) {
            logger.error("Lỗi khi decode JWT secret key: {}", e.getMessage());
            throw e;
        } catch (Exception e) {
            logger.error("Lỗi không mong đợi khi xử lý JWT secret key", e);
            throw new IllegalArgumentException("JWT secret key không hợp lệ", e);
        }
    }

    /**
     * Kiểm tra tài khoản có hợp lệ để tạo token không
     * 
     * 🔒 BẢO MẬT THEO CHUẨN OWASP/OAuth2:
     * 
     * Tại sao PHẢI kiểm tra lock account TRƯỚC KHI tạo token?
     * - Theo OWASP JWT Security Guidelines: "Never issue tokens for locked/disabled accounts"
     * - Theo OAuth2 Access Token Best Practices: "Prevent token generation for locked accounts"
     * - Defense in depth: Ngay cả khi Spring Security đã kiểm tra, JwtUtil cũng phải kiểm tra lại
     * - Tránh trường hợp bypass authentication hoặc token được tạo từ nguồn khác
     * - Đảm bảo token chỉ được tạo cho tài khoản hợp lệ, active, và không bị khóa
     * 
     * Kiểm tra theo thứ tự:
     * 1. Account expired
     * 2. Account locked (BANNED) - QUAN TRỌNG NHẤT
     * 3. Credentials expired
     * 4. Account enabled (active)
     * 
     * @param userDetails UserDetails để kiểm tra (PHẢI load mới từ database)
     * @throws IllegalStateException nếu tài khoản bị khóa, disabled, expired, hoặc credentials expired
     */
    private void validateAccountStatus(UserDetails userDetails) {
        if (userDetails == null) {
            throw new IllegalStateException("UserDetails không được null");
        }

        // Kiểm tra account expired
        if (!userDetails.isAccountNonExpired()) {
            logger.warn("Không thể tạo token: Tài khoản đã hết hạn cho user: {}", userDetails.getUsername());
            throw new IllegalStateException("Tài khoản đã hết hạn");
        }

        // Kiểm tra account locked (BANNED) - QUAN TRỌNG NHẤT
        if (!userDetails.isAccountNonLocked()) {
            logger.warn("Không thể tạo token: Tài khoản bị khóa (banned) cho user: {}", userDetails.getUsername());
            throw new IllegalStateException("Tài khoản đã bị khóa");
        }

        // Kiểm tra credentials expired
        if (!userDetails.isCredentialsNonExpired()) {
            logger.warn("Không thể tạo token: Credentials đã hết hạn cho user: {}", userDetails.getUsername());
            throw new IllegalStateException("Credentials đã hết hạn");
        }

        // Kiểm tra account enabled (active)
        if (!userDetails.isEnabled()) {
            logger.warn("Không thể tạo token: Tài khoản chưa được kích hoạt cho user: {}", userDetails.getUsername());
            throw new IllegalStateException("Tài khoản chưa được kích hoạt");
        }
    }

    /**
     * Tạo access token từ UserDetails
     * 
     * Access token chứa:
     * - Subject: email/username của user (duy nhất)
     * - Authorities: danh sách quyền của user
     * - IssuedAt: thời điểm tạo token
     * - Expiration: thời điểm hết hạn (theo jwt.expiration)
     * 
     * 🔒 BẢO MẬT: Kiểm tra lock account TRƯỚC KHI tạo token
     * - Nếu tài khoản bị khóa, disabled, expired → KHÔNG tạo token
     * - Throw IllegalStateException với message rõ ràng
     * 
     * @param userDetails UserDetails object chứa thông tin user
     * @return JWT access token string
     * @throws IllegalStateException nếu tài khoản bị khóa, disabled, hoặc không hợp lệ
     */
    public String generateAccessToken(UserDetails userDetails) {
        // 🔒 KIỂM TRA LOCK ACCOUNT TRƯỚC KHI TẠO TOKEN
        validateAccountStatus(userDetails);

        Map<String, Object> claims = new HashMap<>();
        claims.put("authorities", userDetails.getAuthorities());
        claims.put("type", "access");
        return createToken(claims, userDetails.getUsername(), expirationTime);
    }

    /**
     * Tạo refresh token từ UserDetails
     * 
     * Refresh token có thời gian hết hạn dài hơn access token,
     * dùng để lấy access token mới khi access token hết hạn.
     * 
     * 🔒 BẢO MẬT: Kiểm tra lock account TRƯỚC KHI tạo token
     * 
     * @param userDetails UserDetails object chứa thông tin user
     * @return JWT refresh token string
     * @throws IllegalStateException nếu tài khoản bị khóa, disabled, hoặc không hợp lệ
     */
    public String generateRefreshToken(UserDetails userDetails) {
        // 🔒 KIỂM TRA LOCK ACCOUNT TRƯỚC KHI TẠO TOKEN
        validateAccountStatus(userDetails);

        Map<String, Object> claims = new HashMap<>();
        claims.put("type", "refresh");
        return createToken(claims, userDetails.getUsername(), refreshExpirationTime);
    }

    /**
     * Tạo JWT token với claims và expiration time
     * 
     * @param claims Map chứa các custom claims
     * @param subject Subject của token (thường là email/username - phải duy nhất)
     * @param expirationTime Thời gian hết hạn tính bằng milliseconds
     * @return JWT token string
     */
    private String createToken(Map<String, Object> claims, String subject, long expirationTime) {
        if (subject == null || subject.isEmpty()) {
            throw new IllegalArgumentException("Subject không được null hoặc rỗng");
        }
        
        Date now = new Date();
        Date expiration = new Date(now.getTime() + expirationTime);

        return Jwts.builder()
                .setClaims(claims)  // jjwt 0.11+ API: setClaims() để set tất cả claims cùng lúc
                .setSubject(subject)
                .setIssuedAt(now)
                .setExpiration(expiration)
                .signWith(getSecretKey())
                .compact();
    }

    /**
     * Validate token với UserDetails
     * 
     * 🔒 BẢO MẬT THEO CHUẨN OWASP/OAuth2/OpenID Connect:
     * 
     * Kiểm tra:
     * 1. Token có hợp lệ không (format, signature, expiration)
     * 2. Subject (username) trong token có khớp với UserDetails không
     * 3. 🔒 Tài khoản có bị khóa, disabled, expired không (BẮT BUỘC!)
     * 
     * Tại sao PHẢI kiểm tra lock account trong validateToken?
     * - Theo OWASP JWT Security Guidelines: "Always validate user status on every request"
     * - Theo OAuth2 Access Token Best Practices: "Revoke tokens immediately when account is locked"
     * - Theo OpenID Connect Session Management: "Invalidate sessions when user is locked"
     * 
     * Token có thể được tạo TRƯỚC KHI tài khoản bị khóa.
     * Nếu không kiểm tra, token vẫn hợp lệ cho đến khi hết hạn → LỖ HỔNG BẢO MẬT NGHIÊM TRỌNG!
     * 
     * Kiểm tra lock account đảm bảo:
     * - Token của user bị khóa sẽ bị reject NGAY LẬP TỨC (không chờ hết hạn)
     * - Admin khóa tài khoản → MỌI token (kể cả còn hạn) bị vô hiệu ngay
     * - Tuân thủ chuẩn bảo mật quốc tế
     * 
     * @param token JWT token string
     * @param userDetails UserDetails để so sánh (PHẢI load mới từ database để có trạng thái mới nhất)
     * @return true nếu token hợp lệ, subject khớp, và tài khoản không bị khóa, false nếu không
     */
    public Boolean validateToken(String token, UserDetails userDetails) {
        try {
            // 1. Kiểm tra format, signature, expiration của token
            final String username = extractUsername(token);
            if (!username.equals(userDetails.getUsername())) {
                logger.debug("Token validation failed: Username không khớp. Token: {}, UserDetails: {}", 
                            username, userDetails.getUsername());
                return false;
            }

            if (isTokenExpired(token)) {
                logger.debug("Token validation failed: Token đã hết hạn cho user: {}", username);
                return false;
            }

            // 2. 🔒 KIỂM TRA LOCK ACCOUNT - BẮT BUỘC THEO CHUẨN OWASP/OAuth2!
            // 
            // Theo OWASP JWT Security Guidelines:
            // "Always validate user account status (locked, disabled, expired) on every token validation"
            // 
            // Theo OAuth2 Access Token Best Practices:
            // "Access tokens MUST be invalidated immediately when user account is locked"
            // 
            // Nếu tài khoản bị khóa SAU KHI token được tạo, token phải bị reject NGAY LẬP TỨC
            // Không được chờ token hết hạn - đây là yêu cầu bảo mật bắt buộc
            
            if (!userDetails.isAccountNonLocked()) {
                logger.warn("Token validation failed (OWASP/OAuth2): Tài khoản bị khóa cho user: {} - Token bị vô hiệu ngay lập tức", username);
                return false;
            }

            if (!userDetails.isEnabled()) {
                logger.warn("Token validation failed (OWASP/OAuth2): Tài khoản chưa được kích hoạt cho user: {} - Token bị vô hiệu ngay lập tức", username);
                return false;
            }

            if (!userDetails.isAccountNonExpired()) {
                logger.warn("Token validation failed (OWASP/OAuth2): Tài khoản đã hết hạn cho user: {} - Token bị vô hiệu ngay lập tức", username);
                return false;
            }

            if (!userDetails.isCredentialsNonExpired()) {
                logger.warn("Token validation failed (OWASP/OAuth2): Credentials đã hết hạn cho user: {} - Token bị vô hiệu ngay lập tức", username);
                return false;
            }

            return true;
        } catch (Exception e) {
            logger.debug("Token validation failed với UserDetails: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Validate token (chỉ kiểm tra format, signature và expiration)
     * 
     * ⚠️ CẢNH BÁO BẢO MẬT:
     * Hàm này KHÔNG kiểm tra lock account vì không có UserDetails.
     * 
     * Theo chuẩn OWASP/OAuth2:
     * - Chỉ dùng hàm này để kiểm tra sơ bộ (format, signature, expiration)
     * - SAU ĐÓ PHẢI gọi validateToken(token, userDetails) để kiểm tra lock account
     * - KHÔNG BAO GIỜ dùng hàm này làm validation cuối cùng cho API requests
     * 
     * Use cases hợp lệ:
     * - Kiểm tra nhanh token format trước khi load UserDetails
     * - Pre-validation để tránh load UserDetails không cần thiết
     * 
     * Use cases KHÔNG hợp lệ:
     * - Validation cuối cùng cho API requests (PHẢI dùng validateToken(token, userDetails))
     * - WebSocket authentication (PHẢI kiểm tra lock account)
     * 
     * @param token JWT token string
     * @return true nếu token hợp lệ và chưa hết hạn, false nếu không
     */
    public Boolean validateToken(String token) {
        try {
            // Parse token để kiểm tra format và signature
            extractAllClaims(token);
            // Kiểm tra expiration
            return !isTokenExpired(token);
        } catch (ExpiredJwtException e) {
            logger.debug("Token đã hết hạn: {}", e.getMessage());
            return false;
        } catch (MalformedJwtException e) {
            logger.debug("Token format không hợp lệ: {}", e.getMessage());
            return false;
        } catch (UnsupportedJwtException e) {
            logger.debug("Token không được hỗ trợ: {}", e.getMessage());
            return false;
        } catch (SecurityException e) {
            logger.debug("Token signature không hợp lệ: {}", e.getMessage());
            return false;
        } catch (IllegalArgumentException e) {
            logger.debug("Token string rỗng hoặc null: {}", e.getMessage());
            return false;
        } catch (Exception e) {
            logger.warn("Lỗi không mong đợi khi validate token", e);
            return false;
        }
    }

    /**
     * Extract username (email) từ token
     * 
     * @param token JWT token string
     * @return Username/email từ subject claim
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * Extract expiration date từ token
     * 
     * @param token JWT token string
     * @return Date object chứa thời điểm hết hạn
     */
    public Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    /**
     * Extract claim từ token bằng function
     * 
     * @param token JWT token string
     * @param claimsResolver Function để extract claim cụ thể
     * @return Giá trị của claim
     * @param <T> Kiểu dữ liệu của claim
     */
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    /**
     * Extract tất cả claims từ token
     * 
     * @param token JWT token string
     * @return Claims object chứa tất cả claims
     * @throws ExpiredJwtException nếu token đã hết hạn
     * @throws MalformedJwtException nếu token format không hợp lệ
     * @throws SecurityException nếu signature không hợp lệ
     */
    private Claims extractAllClaims(String token) {
        try {
            return Jwts.parserBuilder()
                    .setSigningKey(getSecretKey())
                    .build()
                    .parseClaimsJws(token)
                    .getBody();
        } catch (ExpiredJwtException e) {
            logger.debug("Token đã hết hạn khi extract claims");
            throw e;
        } catch (MalformedJwtException e) {
            logger.debug("Token format không hợp lệ khi extract claims");
            throw e;
        } catch (SecurityException e) {
            logger.debug("Token signature không hợp lệ khi extract claims");
            throw e;
        }
    }

    /**
     * Kiểm tra token đã hết hạn chưa
     * 
     * @param token JWT token string
     * @return true nếu token đã hết hạn, false nếu chưa
     */
    private Boolean isTokenExpired(String token) {
        try {
            return extractExpiration(token).before(new Date());
        } catch (Exception e) {
            logger.debug("Lỗi khi kiểm tra expiration: {}", e.getMessage());
            return true; // Coi như đã hết hạn nếu không parse được
        }
    }

    /**
     * Lấy expiration time của access token (milliseconds)
     * 
     * @return Expiration time tính bằng milliseconds
     */
    public long getExpirationTime() {
        return expirationTime;
    }

    /**
     * Lấy expiration time của refresh token (milliseconds)
     * 
     * @return Refresh expiration time tính bằng milliseconds
     */
    public long getRefreshExpirationTime() {
        return refreshExpirationTime;
    }
}
