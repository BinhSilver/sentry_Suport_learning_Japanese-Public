package com.mycompany.sentry.service;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.entity.ForgotPassword;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.ForgotPasswordRepository;
import com.mycompany.sentry.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import com.mycompany.sentry.util.OtpGenerator;

@Service
public class ForgotPasswordService {

    private final ForgotPasswordRepository forgotPasswordRepository;

    private final UserRepository userRepository;
    private final OtpGenerator otpGenerator;

    public ForgotPasswordService(ForgotPasswordRepository forgotPasswordRepository,
                                 UserRepository userRepository,
                                 OtpGenerator otpGenerator) {
        this.forgotPasswordRepository = forgotPasswordRepository;
        this.userRepository = userRepository;
        this.otpGenerator = otpGenerator;
    }

    private String generateOTP(int length) {
        return otpGenerator.generateDigits(length);
    }

    @Transactional
    public String createOrReplaceToken(String email) {
        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            return null;
        }

        // Nếu đã có token và vừa tạo gần đây (<60s), không tạo mới (chống spam)
        Optional<ForgotPassword> existingOpt = forgotPasswordRepository.findByEmail(email);
        if (existingOpt.isPresent()) {
            ForgotPassword existing = existingOpt.get();
            if (existing.getExpirationTime().isAfter(LocalDateTime.now())) {
                LocalDateTime created = existing.getCreatedAt();
                if (created != null && created.isAfter(LocalDateTime.now().minusSeconds(60))) {
                    // báo hiệu đang bị giới hạn tốc độ
                    return ""; // empty string: rate limited
                }
            }
            // Xóa bản ghi cũ để tạo mới
            forgotPasswordRepository.deleteByEmail(email);
        }

        // Tạo token mới
        ForgotPassword fp = new ForgotPassword();
        fp.setUser(userOpt.get());
        fp.setOtp(generateOTP(AppConstants.OTP_LENGTH));
        fp.setExpirationTime(LocalDateTime.now().plusMinutes(AppConstants.OTP_EXPIRY_MINUTES));

        forgotPasswordRepository.save(fp);
        return fp.getOtp();
    }

    @Transactional(readOnly = true)
    public VerificationResult verifyOtp(String email, String otp) {
        Optional<ForgotPassword> fpOpt = forgotPasswordRepository.findByEmailAndOtp(email, otp);
        if (fpOpt.isEmpty()) {
            return VerificationResult.INVALID;
        }

        ForgotPassword fp = fpOpt.get();
        if (fp.getExpirationTime().isBefore(LocalDateTime.now())) {
            return VerificationResult.EXPIRED;
        }

        return VerificationResult.VALID;
    }

    @Transactional
    public void deleteToken(String email) {
        forgotPasswordRepository.deleteByEmail(email);
    }

    public enum VerificationResult {
        VALID,
        EXPIRED,
        INVALID
    }
}


