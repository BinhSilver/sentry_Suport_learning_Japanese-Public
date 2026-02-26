package com.mycompany.sentry.repository;

import com.mycompany.sentry.entity.ForgotPassword;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ForgotPasswordRepository extends JpaRepository<ForgotPassword, Integer> {
    @Query("SELECT fp FROM ForgotPassword fp WHERE fp.user.email = ?1 AND fp.otp = ?2")
    Optional<ForgotPassword> findByEmailAndOtp(String email, String otp);

    @Query("SELECT fp FROM ForgotPassword fp WHERE fp.user.email = ?1")
    Optional<ForgotPassword> findByEmail(String email);

    @Modifying(clearAutomatically = true)
    @Query("DELETE FROM ForgotPassword fp WHERE fp.user.email = ?1")
    void deleteByEmail(String email);
}


