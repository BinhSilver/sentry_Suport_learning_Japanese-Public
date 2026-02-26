package com.mycompany.sentry.util;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.entity.User;

import java.time.LocalDateTime;

/**
 * Utility class để kiểm tra quyền truy cập Premium
 * Tránh duplicate code trong các controller
 */
public class PremiumCheckUtil {

    /**
     * Kiểm tra xem user có quyền truy cập Premium hay không
     * 
     * @param user User cần kiểm tra
     * @return true nếu user có premium hợp lệ, false nếu không
     */
    public static boolean isPremiumValid(User user) {
        if (user == null) {
            return false;
        }

        // Check role: User phải không phải là FREE_USER
        boolean isFreeUser = user.getRoleID() != null 
                && user.getRoleID().equals(AppConstants.ROLE_FREE_USER);
        if (isFreeUser) {
            return false;
        }

        // Check expiration: premiumExpiredAt phải > now()
        boolean isExpired = user.getPremiumExpiredAt() == null 
                || user.getPremiumExpiredAt().isBefore(LocalDateTime.now());
        if (isExpired) {
            return false;
        }

        return true;
    }

    /**
     * Kiểm tra xem user có phải là free user hay không
     * 
     * @param user User cần kiểm tra
     * @return true nếu user là free user, false nếu không
     */
    public static boolean isFreeUser(User user) {
        if (user == null || user.getRoleID() == null) {
            return true; // Null user được coi là free user
        }
        return user.getRoleID().equals(AppConstants.ROLE_FREE_USER);
    }

    /**
     * Kiểm tra xem premium của user đã hết hạn hay chưa
     * 
     * @param user User cần kiểm tra
     * @return true nếu premium đã hết hạn, false nếu chưa hết hạn hoặc không có premium
     */
    public static boolean isPremiumExpired(User user) {
        if (user == null || user.getPremiumExpiredAt() == null) {
            return true; // Không có premium được coi là đã hết hạn
        }
        return user.getPremiumExpiredAt().isBefore(LocalDateTime.now());
    }

    /**
     * Kiểm tra xem user có cần upgrade premium hay không
     * (Tương đương với !isPremiumValid)
     * 
     * @param user User cần kiểm tra
     * @return true nếu user cần upgrade (free hoặc expired), false nếu đã có premium hợp lệ
     */
    public static boolean needsUpgrade(User user) {
        return !isPremiumValid(user);
    }
}

