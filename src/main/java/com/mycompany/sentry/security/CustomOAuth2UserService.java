package com.mycompany.sentry.security;

import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2UserAuthority;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Map;

@Service
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private static final Logger logger = LoggerFactory.getLogger(CustomOAuth2UserService.class);

    @Autowired
    private UserRepository userRepository;

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauth2User = super.loadUser(userRequest);

        // Lấy thông tin từ Google
        String email = oauth2User.getAttribute("email");
        String name = oauth2User.getAttribute("name");
        String picture = oauth2User.getAttribute("picture");

        // Validate required fields
        if (email == null || email.trim().isEmpty()) {
            throw new OAuth2AuthenticationException("Email is required from Google OAuth2");
        }

        // Kiểm tra xem user đã tồn tại chưa
        User existingUser = userRepository.findByEmail(email).orElse(null);
        if (existingUser == null) {
            // Tạo user mới nếu chưa tồn tại
            User newUser = new User();
            newUser.setEmail(email);
            newUser.setFullName(name != null ? name : email); // Fallback to email if name is null
            newUser.setRoleID(1); // Default role USER (free user)
            newUser.setIsActive(true);
            newUser.setIsBan(false); // User mới không bị ban
            if (picture != null && !picture.trim().isEmpty()) {
                newUser.setAvatar(picture); // Lưu avatar từ Google
            }

            userRepository.save(newUser);
        } else {
            // 🔒 KIỂM TRA LOCK ACCOUNT TRƯỚC KHI CHO PHÉP OAuth2 LOGIN
            // Nếu tài khoản bị khóa hoặc chưa active → throw exception
            // Kiểm tra này đảm bảo user bị lock không thể đăng nhập bằng Google OAuth2
            if (Boolean.TRUE.equals(existingUser.getIsBan())) {
                logger.warn("OAuth2 login bị từ chối: Tài khoản đã bị khóa cho email: {}", email);
                throw new OAuth2AuthenticationException("Tài khoản đã bị khóa. Vui lòng liên hệ admin để được hỗ trợ.");
            }
            
            if (existingUser.getIsActive() == null || !existingUser.getIsActive()) {
                logger.warn("OAuth2 login bị từ chối: Tài khoản chưa được kích hoạt cho email: {}", email);
                throw new OAuth2AuthenticationException("Tài khoản chưa được kích hoạt. Vui lòng kích hoạt tài khoản trước.");
            }
            
            // Cập nhật thông tin nếu cần
            boolean updated = false;
            if (existingUser.getAvatar() == null && picture != null && !picture.trim().isEmpty()) {
                existingUser.setAvatar(picture);
                updated = true;
            }
            if (existingUser.getFullName() == null && name != null && !name.trim().isEmpty()) {
                existingUser.setFullName(name);
                updated = true;
            }
            if (updated) {
                userRepository.save(existingUser);
            }
        }

        // Tạo OAuth2User với email làm name attribute (đảm bảo không null)
        Map<String, Object> attributes = oauth2User.getAttributes();
        return new DefaultOAuth2User(
            Collections.singleton(new OAuth2UserAuthority(attributes)),
            attributes,
            "email" // Sử dụng email làm name attribute thay vì "id" có thể null
        );
    }
}
