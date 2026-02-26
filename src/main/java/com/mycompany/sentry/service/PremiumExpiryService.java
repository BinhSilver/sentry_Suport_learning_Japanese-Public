package com.mycompany.sentry.service;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Service tự động hạ cấp Premium khi gói Premium hết hạn.
 *
 * ✅ THEO CHUẨN SUBSCRIPTION QUỐC TẾ (Stripe, Apple, Google, Netflix):
 * - Kiểm tra User.premiumExpiredAt (đã được tính từ paymentDate.plusMonths())
 * - Chạy mỗi giờ để đảm bảo hạ cấp chính xác theo thời gian thực
 * - KHÔNG xóa dữ liệu Payments (history-safe ledger)
 * - Chỉ cập nhật role của User về ROLE_FREE_USER khi premiumExpiredAt < now
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PremiumExpiryService {

    private final UserRepository userRepository;

    /**
     * Chạy mỗi giờ (00 phút mỗi giờ) để hạ cấp tài khoản hết hạn Premium.
     * 
     * ✅ THEO CHUẨN SUBSCRIPTION QUỐC TẾ:
     * - Tìm tất cả User có premiumExpiredAt < now (đã hết hạn)
     * - Nếu user đang là ROLE_PREMIUM_USER thì chuyển về ROLE_FREE_USER
     * - KHÔNG xóa dữ liệu Payments để giữ lịch sử (history-safe ledger)
     * 
     * Cron: "0 0 * * * *" = mỗi giờ lúc 00 phút
     * Nếu muốn chạy mỗi 30 phút: "0 0,30 * * * *"
     */
    @Scheduled(cron = "0 0 * * * *")  // Mỗi giờ
    @Transactional
    public void downgradeExpiredPremiumUsers() {
        LocalDateTime now = LocalDateTime.now();
        log.info("🔍 [PremiumExpiry] Checking expired premium users at {}", now);
        
        // ✅ Tìm users có premiumExpiredAt < now (đã hết hạn)
        List<User> expiredUsers = userRepository.findExpiredPremiumUsers(now);

        if (expiredUsers == null || expiredUsers.isEmpty()) {
            log.debug("🔎 [PremiumExpiry] No expired premium users at {}", now);
            return;
        }

        int downgradedCount = 0;

        for (User user : expiredUsers) {
            Integer roleID = user.getRoleID();
            LocalDateTime expiredAt = user.getPremiumExpiredAt();
            
            if (roleID == null) {
                continue;
            }
            
            // Xử lý case: ROLE_PREMIUM_USER (2) → ROLE_FREE_USER (1)
            if (roleID.equals(AppConstants.ROLE_PREMIUM_USER)) {
                Integer oldRole = user.getRoleID();
                user.setRoleID(AppConstants.ROLE_FREE_USER);
                // Giữ nguyên premiumExpiredAt để có thể thống kê sau này
                
                downgradedCount++;
                log.info("⬇️ [PremiumExpiry] Downgraded userID {} from role {} to {} - expiredAt: {}",
                        user.getUserID(), oldRole, AppConstants.ROLE_FREE_USER, expiredAt);
            } 
            // Xử lý case: ROLE_TEACHER (3) có premium hết hạn
            // Scenario: FREE_USER → PREMIUM_USER → TEACHER (promoted by admin)
            // Khi premium hết hạn: Giữ nguyên TEACHER role, chỉ mất quyền premium
            // (isPremiumValid() sẽ trả về false vì premiumExpiredAt < now)
            else if (roleID.equals(AppConstants.ROLE_TEACHER)) {
                log.info("ℹ️ [PremiumExpiry] Teacher userID {} has expired premium but keeping TEACHER role - expiredAt: {}",
                        user.getUserID(), expiredAt);
                // Không cần làm gì - TEACHER role được giữ nguyên
                // Premium check sẽ tự động fail vì premiumExpiredAt < now
            }
            // ADMIN (4) không cần xử lý - luôn giữ role, premium chỉ là bonus feature
        }

        if (downgradedCount > 0) {
            userRepository.saveAll(expiredUsers);
            log.info("✅ [PremiumExpiry] Downgraded {} premium users at {}", downgradedCount, now);
        } else {
            log.debug("ℹ️ [PremiumExpiry] Found {} expired users but none with ROLE_PREMIUM_USER to downgrade at {}", 
                    expiredUsers.size(), now);
        }
    }
}


