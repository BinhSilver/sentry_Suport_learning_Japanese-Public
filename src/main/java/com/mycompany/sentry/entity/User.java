package com.mycompany.sentry.entity;

import com.mycompany.sentry.constant.AppConstants;
import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

@Entity
@Table(name = "Users")
@Data
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer userID;

    @Column(name = "RoleID")
    private Integer roleID;

    @Column(name = "Email", unique = true, nullable = false)
    private String email;

    @Column(name = "Password")
    private String password;

    @Column(name = "FullName")
    private String fullName;

    @Column(name = "CreatedAt")
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "IsActive")
    private Boolean isActive = true;

    @Column(name = "IsBan")
    private Boolean isBan = false;

    @Column(name = "PhoneNumber")
    private String phoneNumber;

    @Column(name = "JapaneseLevel")
    private String japaneseLevel;

    @Column(name = "Avatar")
    private String avatar;

    @Column(name = "Gender")
    private String gender = AppConstants.DEFAULT_GENDER;

    /**
     * Ngày hết hạn Premium (theo chuẩn subscription quốc tế)
     * - Tính từ thời điểm thanh toán (paymentDate) + thời hạn gói (durationSnapshot)
     * - Giữ nguyên giờ/phút/giây của thời điểm thanh toán
     * - Ví dụ: Thanh toán lúc 10:00 - 03/10/2025, gói 1 tháng → Hết hạn: 10:00 - 03/11/2025
     */
    @Column(name = "PremiumExpiredAt")
    private LocalDateTime premiumExpiredAt;
}