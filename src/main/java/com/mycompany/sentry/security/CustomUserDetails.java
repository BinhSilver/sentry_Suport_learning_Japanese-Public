package com.mycompany.sentry.security;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.entity.User;
import lombok.AllArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;

/**
 * CustomUserDetails implement UserDetails của Spring Security
 * Wrapper cho User entity để tích hợp với Spring Security
 * 
 * 🔒 BẢO MẬT THEO CHUẨN OWASP/OAuth2:
 * - isAccountNonLocked(): Kiểm tra user có bị ban (isBan) không
 * - isEnabled(): Kiểm tra user có active (isActive) không
 * - Các method này được JwtUtil.validateToken() sử dụng để kiểm tra lock account
 * - Tuân thủ OWASP JWT Security Guidelines: Always validate user status
 */
@AllArgsConstructor
public class CustomUserDetails implements UserDetails {

    private User user;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // Map roleID sang role name
        String roleName;
        if (user.getRoleID().equals(AppConstants.ROLE_FREE_USER)) {
            roleName = "ROLE_USER"; // FreeUser
        } else if (user.getRoleID().equals(AppConstants.ROLE_PREMIUM_USER)) {
            roleName = "ROLE_PREMIUM"; // PremiumUser
        } else if (user.getRoleID().equals(AppConstants.ROLE_TEACHER)) {
            roleName = "ROLE_TEACHER"; // Teacher
        } else if (user.getRoleID().equals(AppConstants.ROLE_ADMIN)) {
            roleName = "ROLE_ADMIN"; // Admin
        } else {
            roleName = "ROLE_USER";
        }
        return Collections.singletonList(new SimpleGrantedAuthority(roleName));
    }

    @Override
    public String getPassword() {
        return user.getPassword();
    }

    @Override
    public String getUsername() {
        return user.getEmail(); // Sử dụng email làm username
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    /**
     * Kiểm tra tài khoản có bị khóa (locked) không
     * 
     * 🔒 BẢO MẬT THEO CHUẨN OWASP/OAuth2:
     * - Theo OWASP JWT Security Guidelines: "Account locked status must be checked on every token validation"
     * - Nếu user.getIsBan() = true → account bị khóa → return false
     * - JwtUtil.validateToken() sẽ sử dụng method này để reject token của locked account
     * 
     * @return true nếu account không bị khóa, false nếu bị khóa (banned)
     */
    @Override
    public boolean isAccountNonLocked() {
        return !user.getIsBan(); // Nếu bị ban thì lock account
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /**
     * Kiểm tra tài khoản có được kích hoạt (enabled) không
     * 
     * 🔒 BẢO MẬT THEO CHUẨN OWASP/OAuth2:
     * - Theo OWASP JWT Security Guidelines: "Account enabled status must be checked on every token validation"
     * - Nếu user.getIsActive() = false hoặc null → account chưa kích hoạt → return false
     * - JwtUtil.validateToken() sẽ sử dụng method này để reject token của disabled account
     * 
     * @return true nếu account đã được kích hoạt (isActive = true), false nếu chưa kích hoạt
     */
    @Override
    public boolean isEnabled() {
        return user.getIsActive() != null && user.getIsActive(); // Chỉ active nếu đã verify OTP
    }

    /**
     * Lấy User entity gốc
     */
    public User getUser() {
        return user;
    }
}
