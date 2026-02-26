package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserManagementDTO {
    private Integer userID;
    private String email;
    private String fullName;
    private String phoneNumber;
    private Integer roleID;
    private Boolean isActive;
    private Boolean isLocked; // mapped from isBan
    private LocalDateTime createdAt;
    private String avatar;
    private String gender; // Thêm trường gender

    // Helper methods for template
    public String getRoleName() {
        return switch (roleID) {
            case 1 -> "Miễn phí";
            case 2 -> "Premium";
            case 3 -> "Giáo viên";
            case 4 -> "Quản trị viên";
            default -> "Không xác định";
        };
    }

    public String getStatusName() {
        if (isLocked != null && isLocked) {
            return "Bị khóa";
        } else {
            return "Hoạt động";
        }
    }

    public String getRoleColorClass() {
        return switch (roleID) {
            case 2 -> "bg-yellow-100 text-yellow-800";
            case 3 -> "bg-blue-100 text-blue-800";
            case 4 -> "bg-purple-100 text-purple-800";
            default -> "bg-gray-100 text-gray-800";
        };
    }

    public String getStatusColorClass() {
        if (isLocked != null && isLocked) {
            return "bg-orange-100 text-orange-800";
        } else if (isActive != null && isActive) {
            return "bg-green-100 text-green-800";
        } else {
            return "bg-red-100 text-red-800";
        }
    }

    /**
     * Get avatar URL với logic mặc định theo gender
     * Nếu có avatar → dùng avatar đó
     * Nếu không → dùng avatar mặc định theo gender (nam.jpg, nu.jpg)
     */
    public String getAvatarUrl() {
        // Nếu có avatar đã set thì dùng avatar đó
        if (avatar != null && !avatar.trim().isEmpty()) {
            return avatar;
        }

        // Nếu chưa có avatar, dùng avatar mặc định theo gender
        return getDefaultAvatarByGender();
    }

    /**
     * Lấy avatar mặc định dựa trên gender
     */
    private String getDefaultAvatarByGender() {
        if (gender == null || gender.trim().isEmpty()) {
            return "/images/default-avatar.png";
        }

        return switch (gender.toLowerCase()) {
            case "nam" -> "/images/nam.jpg";
            case "nữ", "nu" -> "/images/nu.jpg";
            default -> "/images/default-avatar.png";
        };
    }

    /**
     * Check if user has custom avatar (not default)
     */
    public boolean hasCustomAvatar() {
        return avatar != null && !avatar.trim().isEmpty();
    }

    /**
     * Check if using default avatar
     */
    public boolean isUsingDefaultAvatar() {
        return !hasCustomAvatar();
    }
}
