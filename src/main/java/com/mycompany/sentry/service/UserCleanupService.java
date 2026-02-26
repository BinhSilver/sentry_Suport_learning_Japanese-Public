package com.mycompany.sentry.service;

import com.mycompany.sentry.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Service để cleanup các user chưa active sau một thời gian
 * Chạy tự động mỗi ngày để xóa các user đăng ký nhưng chưa verify OTP
 */
@Service
public class UserCleanupService {

    private static final Logger logger = LoggerFactory.getLogger(UserCleanupService.class);
    
    // Thời gian hết hạn: 24 giờ (có thể cấu hình trong application.properties)
    private static final int EXPIRY_HOURS = 24;

    @Autowired
    private UserRepository userRepository;

    /**
     * Xóa các user chưa active sau 24 giờ
     * Chạy mỗi ngày lúc 2:00 AM
     */
    @Scheduled(cron = "0 0 2 * * ?") // Chạy mỗi ngày lúc 2:00 AM
    @Transactional
    public void cleanupInactiveUsers() {
        try {
            LocalDateTime expiryTime = LocalDateTime.now().minusHours(EXPIRY_HOURS);
            
            // Xóa trực tiếp từ database (hiệu quả hơn)
            int count = userRepository.deleteInactiveUsersBefore(expiryTime);

            if (count == 0) {
                logger.debug("Không có user chưa active nào cần xóa");
                return;
            }
            
            logger.info("Đã xóa {} user chưa active sau {} giờ", count, EXPIRY_HOURS);
        } catch (Exception e) {
            logger.error("Lỗi khi cleanup inactive users", e);
        }
    }

    /**
     * Xóa các user chưa active sau 24 giờ (manual trigger)
     * Có thể gọi từ admin hoặc API
     */
    @Transactional
    public int cleanupInactiveUsersManual() {
        try {
            LocalDateTime expiryTime = LocalDateTime.now().minusHours(EXPIRY_HOURS);
            
            int count = userRepository.deleteInactiveUsersBefore(expiryTime);

            if (count == 0) {
                logger.debug("Không có user chưa active nào cần xóa (manual)");
                return 0;
            }
            
            logger.info("Đã xóa {} user chưa active (manual cleanup)", count);
            return count;
        } catch (Exception e) {
            logger.error("Lỗi khi cleanup inactive users (manual)", e);
            throw e;
        }
    }
}

