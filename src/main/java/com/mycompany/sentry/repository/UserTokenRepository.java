package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.UserToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserTokenRepository extends JpaRepository<UserToken, Integer> {
    
    /**
     * Tìm token theo refreshID
     */
    Optional<UserToken> findByRefreshID(String refreshID);
    
    /**
     * Tìm tất cả token của user chưa bị revoke và chưa hết hạn
     */
    @Query("SELECT ut FROM UserToken ut WHERE ut.user.userID = :userId " +
           "AND ut.isRevoked = false AND ut.expiresAt > :now")
    List<UserToken> findActiveTokensByUser(@Param("userId") Integer userId, @Param("now") LocalDateTime now);
    
    /**
     * Tìm token theo deviceID và userID
     */
    @Query("SELECT ut FROM UserToken ut WHERE ut.user.userID = :userId " +
           "AND ut.deviceID = :deviceID AND ut.isRevoked = false AND ut.expiresAt > :now")
    Optional<UserToken> findByUserAndDevice(@Param("userId") Integer userId, 
                                             @Param("deviceID") String deviceID, 
                                             @Param("now") LocalDateTime now);
    
    /**
     * Revoke tất cả token của user
     */
    @Modifying
    @Transactional
    @Query("UPDATE UserToken ut SET ut.isRevoked = true WHERE ut.user.userID = :userId")
    void revokeAllUserTokens(@Param("userId") Integer userId);
    
    /**
     * Xóa các token đã hết hạn
     */
    @Modifying
    @Transactional
    @Query("DELETE FROM UserToken ut WHERE ut.expiresAt < :now")
    void deleteExpiredTokens(@Param("now") LocalDateTime now);
}

