package com.mycompany.sentry.repository;

import com.mycompany.sentry.dto.TimeSeriesDTO;
import com.mycompany.sentry.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {
    Optional<User> findByEmail(String email);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE User u SET u.password = ?2 WHERE u.email = ?1")
    int updatePasswordByEmail(String email, String encodedPassword);

    // Search users by name or email
    @Query("SELECT u FROM User u WHERE LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<User> searchByNameOrEmail(String keyword);

    // Count users by month and year
    @Query("SELECT COUNT(u) FROM User u WHERE YEAR(u.createdAt) = :year AND MONTH(u.createdAt) = :month")
    Long countUsersByMonth(int year, int month);

    // Count premium users by month and year (assuming roleID = 2 is premium)
    @Query("SELECT COUNT(u) FROM User u WHERE u.roleID = 2 AND YEAR(u.createdAt) = :year AND MONTH(u.createdAt) = :month")
    Long countPremiumUsersByMonth(int year, int month);

    // Count users by month (group by year-month) - Native MySQL
    @Query(value = "SELECT DATE_FORMAT(u.CreatedAt, '%Y-%m') AS period, COUNT(u.UserID) AS count " +
            "FROM Users u GROUP BY DATE_FORMAT(u.CreatedAt, '%Y-%m') " +
            "ORDER BY DATE_FORMAT(u.CreatedAt, '%Y-%m')", nativeQuery = true)
    List<Object[]> countUsersByMonthRaw();

    default List<TimeSeriesDTO> countUsersByMonth() {
        return countUsersByMonthRaw().stream()
                .map(row -> new TimeSeriesDTO((String) row[0], (Long) row[1]))
                .toList();
    }

    // Count users by year (group by year) - Native MySQL
    @Query(value = "SELECT YEAR(u.CreatedAt) AS period, COUNT(u.UserID) AS count " +
            "FROM Users u GROUP BY YEAR(u.CreatedAt) " +
            "ORDER BY YEAR(u.CreatedAt)", nativeQuery = true)
    List<Object[]> countUsersByYearRaw();

    default List<TimeSeriesDTO> countUsersByYear() {
        return countUsersByYearRaw().stream()
                .map(row -> new TimeSeriesDTO(String.valueOf((Integer) row[0]), (Long) row[1]))
                .toList();
    }

    @Query("SELECT new com.mycompany.sentry.dto.UserManagementDTO(u.userID, u.email, u.fullName, u.phoneNumber, u.roleID, u.isActive, u.isBan, u.createdAt, u.avatar, u.gender) " +
           "FROM User u WHERE " +
           "(:search IS NULL OR :search = '' OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :search, '%')) OR LOWER(u.email) LIKE LOWER(CONCAT('%', :search, '%'))) AND " +
           "(:roleId IS NULL OR :roleId = 'All Roles' OR CAST(u.roleID AS string) = :roleId) AND " +
           "(:status IS NULL OR :status = 'All Status' OR " +
           "(:status = 'Active' AND u.isActive = true AND (u.isBan IS NULL OR u.isBan = false)) OR " +
           "(:status = 'Inactive' AND (u.isActive IS NULL OR u.isActive = false)) OR " +
           "(:status = 'Suspended' AND u.isBan = true))")
    Page<com.mycompany.sentry.dto.UserManagementDTO> findUsersWithFilters(String search, String roleId, String status, Pageable pageable);

    /**
     * Tìm tất cả users có premiumExpiredAt < now (đã hết hạn Premium)
     * Dùng cho scheduled job tự động hạ cấp user
     */
    @Query("SELECT u FROM User u WHERE u.premiumExpiredAt IS NOT NULL AND u.premiumExpiredAt < :now")
    List<User> findExpiredPremiumUsers(java.time.LocalDateTime now);
    /**
     * Tìm tất cả user chưa active và đã tạo trước thời gian chỉ định
     * Dùng cho cleanup service
     */
    @Query("SELECT u FROM User u WHERE (u.isActive IS NULL OR u.isActive = false) AND u.createdAt < :expiryTime")
    List<User> findInactiveUsersBefore(LocalDateTime expiryTime);

    /**
     * Xóa tất cả user chưa active và đã tạo trước thời gian chỉ định
     * Dùng cho cleanup service
     */
    @Modifying(clearAutomatically = true)
    @Query("DELETE FROM User u WHERE (u.isActive IS NULL OR u.isActive = false) AND u.createdAt < :expiryTime")
    int deleteInactiveUsersBefore(LocalDateTime expiryTime);
}