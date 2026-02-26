package com.mycompany.sentry.service;

import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.entity.UserToken;
import com.mycompany.sentry.repository.UserRepository;
import com.mycompany.sentry.repository.UserTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class UserTokenService {

    private final UserTokenRepository userTokenRepository;
    private final UserRepository userRepository;

    public UserTokenService(UserTokenRepository userTokenRepository, UserRepository userRepository) {
        this.userTokenRepository = userTokenRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    @SuppressWarnings("null")
    public UserToken saveToken(User user, String token, String deviceID, String ipAddress, LocalDateTime expiresAt) {
        Integer userId = user.getUserID();
        User managedUser = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));

        UserToken userToken = new UserToken();
        userToken.setUser(managedUser);
        userToken.setToken(token);
        userToken.setRefreshID(UUID.randomUUID().toString());
        userToken.setDeviceID(deviceID != null && !deviceID.isEmpty() ? deviceID : UUID.randomUUID().toString());
        userToken.setIpAddress(ipAddress);
        userToken.setExpiresAt(expiresAt);
        userToken.setIsRevoked(false);

        return userTokenRepository.saveAndFlush(userToken);
    }
}

