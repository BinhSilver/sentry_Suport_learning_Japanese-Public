package com.mycompany.sentry.service;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.entity.OTP;
import com.mycompany.sentry.repository.OTPRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import com.mycompany.sentry.util.OtpGenerator;

@Service
public class OTPService {

    private static final Logger logger = LoggerFactory.getLogger(OTPService.class);

    @Autowired
    private OTPRepository otpRepository;

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Autowired
    private OtpGenerator otpGenerator;

    /**
     * Tạo và lưu OTP cho email
     * @param email Email cần gửi OTP
     * @return Mã OTP đã tạo
     */
    @Transactional
    public String generateAndSaveOTP(String email) {
        // Đánh dấu tất cả OTP cũ của email này là đã dùng
        otpRepository.markAllAsUsedByEmail(email);

        // Tạo OTP mới
        String otpCode = otpGenerator.generateDigits(AppConstants.OTP_LENGTH);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(AppConstants.OTP_EXPIRY_MINUTES);

        OTP otp = new OTP();
        otp.setEmail(email);
        otp.setCode(otpCode);
        otp.setExpiresAt(expiresAt);
        otp.setIsUsed(false);
        otp.setCreatedAt(LocalDateTime.now());

        otpRepository.save(otp);

        return otpCode;
    }

    /**
     * Gửi OTP qua email bất đồng bộ (không chặn request)
     * @param email Email nhận OTP
     * @param otpCode Mã OTP
     */
    @Async("emailTaskExecutor")
    public void sendOTPByEmailAsync(String email, String otpCode) {
        try {
            sendOTPByEmail(email, otpCode);
        } catch (Exception e) {
            logger.error("Lỗi khi gửi email OTP bất đồng bộ đến: {}", email, e);
            // In ra console như fallback
            printOTPToConsole(email, otpCode);
        }
    }

    /**
     * Gửi OTP qua email (throw exception nếu thất bại - dùng trong transaction)
     * @param email Email nhận OTP
     * @param otpCode Mã OTP
     * @throws RuntimeException nếu không thể gửi email OTP
     * @deprecated Sử dụng sendOTPByEmailAsync() thay thế để tránh chặn request
     */
    @Deprecated
    public void sendOTPByEmailOrThrow(String email, String otpCode) {
        if (!sendOTPByEmail(email, otpCode)) {
            throw new RuntimeException(AppConstants.MSG_OTP_SEND_FAILED + email);
        }
    }

    /**
     * Gửi OTP qua email
     * @param email Email nhận OTP
     * @param otpCode Mã OTP
     * @return true nếu gửi thành công, false nếu không
     */
    public boolean sendOTPByEmail(String email, String otpCode) {
        // Nếu có mailSender (đã cấu hình email), gửi email thật
        if (mailSender != null) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(email);
                message.setSubject(AppConstants.EMAIL_OTP_SUBJECT);
                message.setText(
                    AppConstants.EMAIL_OTP_GREETING + "\n\n" +
                    AppConstants.EMAIL_OTP_BODY_REGISTRATION + "\n" +
                    AppConstants.EMAIL_OTP_BODY_CODE + otpCode + "\n\n" +
                    AppConstants.EMAIL_OTP_BODY_EXPIRY + AppConstants.OTP_EXPIRY_MINUTES + AppConstants.EMAIL_OTP_BODY_EXPIRY_UNIT + "\n" +
                    AppConstants.EMAIL_OTP_BODY_WARNING + "\n\n" +
                    AppConstants.EMAIL_OTP_SIGNATURE
                );
                message.setFrom(AppConstants.EMAIL_FROM_ADDRESS);

                mailSender.send(message);
                logger.info("Email OTP đã được gửi đến: {}", email);
                return true;
            } catch (Exception e) {
                logger.error("Lỗi gửi email OTP đến: {}", email, e);
                // Fallback: in ra console nếu gửi email thất bại
                printOTPToConsole(email, otpCode);
                return false;
            }
        } else {
            // Nếu chưa cấu hình email, chỉ in ra console
            printOTPToConsole(email, otpCode);
            return true;
        }
    }

    /**
     * Gửi OTP quên mật khẩu qua email
     */
    public boolean sendForgotPasswordOTPByEmail(String email, String otpCode) {
        if (mailSender != null) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(email);
                message.setSubject(AppConstants.EMAIL_FP_SUBJECT);
                message.setText(
                    AppConstants.EMAIL_OTP_GREETING + "\n\n" +
                    AppConstants.EMAIL_FP_BODY_INTRO + "\n" +
                    AppConstants.EMAIL_OTP_BODY_CODE + otpCode + "\n\n" +
                    AppConstants.EMAIL_OTP_BODY_EXPIRY + AppConstants.OTP_EXPIRY_MINUTES + AppConstants.EMAIL_OTP_BODY_EXPIRY_UNIT + "\n" +
                    AppConstants.EMAIL_OTP_BODY_WARNING + "\n\n" +
                    AppConstants.EMAIL_OTP_SIGNATURE
                );
                message.setFrom(AppConstants.EMAIL_FROM_ADDRESS);

                mailSender.send(message);
                logger.info("Email OTP quên mật khẩu đã được gửi đến: {}", email);
                return true;
            } catch (Exception e) {
                logger.error("Lỗi gửi email OTP quên mật khẩu đến: {}", email, e);
                printOTPToConsole(email, otpCode);
                return false;
            }
        } else {
            printOTPToConsole(email, otpCode);
            return true;
        }
    }

    /**
     * In OTP ra console (cho development hoặc khi không có email config)
     */
    private void printOTPToConsole(String email, String otpCode) {
        logger.info("OTP cho email: {}", email);
        logger.info("Mã OTP: {}", otpCode);
        logger.info("Mã OTP hết hạn sau: {} phút", AppConstants.OTP_EXPIRY_MINUTES);
    }

    /**
     * Xác thực OTP
     * @param email Email của user
     * @param code Mã OTP nhập vào
     * @return true nếu OTP hợp lệ, false nếu không
     */
    @Transactional
    public boolean verifyOTP(String email, String code) {
        LocalDateTime now = LocalDateTime.now();
        Optional<OTP> otpOpt = otpRepository.findByEmailAndCodeAndIsUsedFalseAndExpiresAtAfter(
            email, code, now
        );

        if (otpOpt.isPresent()) {
            OTP otp = otpOpt.get();
            otp.setIsUsed(true);
            otpRepository.save(otp);
            return true;
        }

        return false;
    }

    /**
     * Kiểm tra xem email có OTP hợp lệ chưa hết hạn không
     */
    public boolean hasValidOTP(String email) {
        LocalDateTime now = LocalDateTime.now();
        Optional<OTP> otpOpt = otpRepository.findTopByEmailAndIsUsedFalseAndExpiresAtAfterOrderByCreatedAtDesc(
            email, now
        );
        return otpOpt.isPresent();
    }

    /**
     * Gửi email thông báo ban người dùng bất đồng bộ
     * @param email Email của người dùng bị ban
     */
    @Async("emailTaskExecutor")
    public void sendBanNotificationEmailAsync(String email) {
        logger.info("Bắt đầu gửi email thông báo ban bất đồng bộ đến: {}", email);
        try {
            boolean success = sendBanNotificationEmail(email);
            if (success) {
                logger.info("Email thông báo ban đã được gửi thành công đến: {}", email);
            } else {
                logger.warn("Email thông báo ban gửi thất bại đến: {}", email);
            }
        } catch (Exception e) {
            logger.error("Lỗi khi gửi email thông báo ban đến: {}", email, e);
        }
    }

    /**
     * Gửi email thông báo ban người dùng
     * @param email Email của người dùng bị ban
     * @return true nếu gửi thành công, false nếu không
     */
    public boolean sendBanNotificationEmail(String email) {
        logger.debug("Chuẩn bị gửi email thông báo ban đến: {}", email);

        // Nếu có mailSender (đã cấu hình email), gửi email thật
        if (mailSender != null) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(email);
                message.setSubject(AppConstants.EMAIL_BAN_SUBJECT);
                message.setText(
                    AppConstants.EMAIL_OTP_GREETING + "\n\n" +
                    AppConstants.EMAIL_BAN_BODY_INTRO + "\n\n" +
                    AppConstants.EMAIL_BAN_BODY_APPEAL + "\n\n" +
                    AppConstants.EMAIL_BAN_SIGNATURE
                );
                message.setFrom(AppConstants.EMAIL_FROM_ADDRESS);

                logger.debug("Đang gửi email thông báo ban đến: {}", email);
                mailSender.send(message);
                logger.info("Email thông báo ban đã được gửi thành công đến: {}", email);
                return true;
            } catch (Exception e) {
                logger.error("Lỗi gửi email thông báo ban đến: {}", email, e);
                return false;
            }
        } else {
            // Nếu chưa cấu hình email, chỉ log
            logger.info("Email thông báo ban sẽ được gửi đến: {} (chưa cấu hình mailSender)", email);
            logger.debug("Nội dung email: Tài khoản đã bị khóa do vi phạm quy định");
            return true;
        }
    }
    
    /**
     * Gửi email thông báo duyệt đơn giáo viên bất đồng bộ
     * @param email Email của giáo viên
     * @param fullName Tên đầy đủ của giáo viên
     */
    @Async("emailTaskExecutor")
    public void sendTeacherApprovalEmailAsync(String email, String fullName) {
        logger.info("Bắt đầu gửi email duyệt giáo viên bất đồng bộ đến: {}", email);
        try {
            boolean success = sendTeacherApprovalEmail(email, fullName);
            if (success) {
                logger.info("Email duyệt giáo viên đã được gửi thành công đến: {}", email);
            } else {
                logger.warn("Email duyệt giáo viên gửi thất bại đến: {}", email);
            }
        } catch (Exception e) {
            logger.error("Lỗi khi gửi email duyệt giáo viên đến: {}", email, e);
        }
    }
    
    /**
     * Gửi email thông báo duyệt đơn giáo viên
     * @param email Email của giáo viên
     * @param fullName Tên đầy đủ của giáo viên
     * @return true nếu gửi thành công, false nếu không
     */
    public boolean sendTeacherApprovalEmail(String email, String fullName) {
        logger.debug("Chuẩn bị gửi email duyệt giáo viên đến: {}", email);
        
        if (mailSender != null) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(email);
                message.setSubject(AppConstants.EMAIL_TEACHER_APPROVAL_SUBJECT);
                message.setText(
                    AppConstants.EMAIL_TEACHER_APPROVAL_GREETING + " " + fullName + ",\n\n" +
                    AppConstants.EMAIL_TEACHER_APPROVAL_BODY_SUCCESS + "\n\n" +
                    AppConstants.EMAIL_TEACHER_APPROVAL_BODY_FEATURES + "\n\n" +
                    AppConstants.EMAIL_TEACHER_APPROVAL_BODY_ACTION + "\n\n" +
                    AppConstants.EMAIL_BAN_SIGNATURE
                );
                message.setFrom(AppConstants.EMAIL_FROM_ADDRESS);
                
                logger.debug("Đang gửi email duyệt giáo viên đến: {}", email);
                mailSender.send(message);
                logger.info("Email duyệt giáo viên đã được gửi thành công đến: {}", email);
                return true;
            } catch (Exception e) {
                logger.error("Lỗi gửi email duyệt giáo viên đến: {}", email, e);
                return false;
            }
        } else {
            logger.info("Email duyệt giáo viên sẽ được gửi đến: {} (chưa cấu hình mailSender)", email);
            logger.debug("Nội dung email: Đơn đăng ký giáo viên đã được duyệt");
            return true;
        }
    }
    
    /**
     * Gửi email thông báo từ chối đơn giáo viên bất đồng bộ
     * @param email Email của người đăng ký
     * @param fullName Tên đầy đủ của người đăng ký
     * @param rejectionReason Lý do từ chối
     */
    @Async("emailTaskExecutor")
    public void sendTeacherRejectionEmailAsync(String email, String fullName, String rejectionReason) {
        logger.info("Bắt đầu gửi email từ chối giáo viên bất đồng bộ đến: {}", email);
        try {
            boolean success = sendTeacherRejectionEmail(email, fullName, rejectionReason);
            if (success) {
                logger.info("Email từ chối giáo viên đã được gửi thành công đến: {}", email);
            } else {
                logger.warn("Email từ chối giáo viên gửi thất bại đến: {}", email);
            }
        } catch (Exception e) {
            logger.error("Lỗi khi gửi email từ chối giáo viên đến: {}", email, e);
        }
    }
    
    /**
     * Gửi email thông báo từ chối đơn giáo viên
     * @param email Email của người đăng ký
     * @param fullName Tên đầy đủ của người đăng ký
     * @param rejectionReason Lý do từ chối
     * @return true nếu gửi thành công, false nếu không
     */
    public boolean sendTeacherRejectionEmail(String email, String fullName, String rejectionReason) {
        logger.debug("Chuẩn bị gửi email từ chối giáo viên đến: {}", email);
        
        if (mailSender != null) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setTo(email);
                message.setSubject(AppConstants.EMAIL_TEACHER_REJECTION_SUBJECT);
                message.setText(
                    AppConstants.EMAIL_TEACHER_REJECTION_GREETING + " " + fullName + ",\n\n" +
                    AppConstants.EMAIL_TEACHER_REJECTION_BODY_INTRO + "\n\n" +
                    AppConstants.EMAIL_TEACHER_REJECTION_BODY_REASON + "\n" +
                    rejectionReason + "\n\n" +
                    AppConstants.EMAIL_TEACHER_REJECTION_BODY_ACTION + "\n\n" +
                    AppConstants.EMAIL_TEACHER_REJECTION_BODY_CLOSING + "\n\n" +
                    AppConstants.EMAIL_BAN_SIGNATURE
                );
                message.setFrom(AppConstants.EMAIL_FROM_ADDRESS);
                
                logger.debug("Đang gửi email từ chối giáo viên đến: {}", email);
                mailSender.send(message);
                logger.info("Email từ chối giáo viên đã được gửi thành công đến: {}", email);
                return true;
            } catch (Exception e) {
                logger.error("Lỗi gửi email từ chối giáo viên đến: {}", email, e);
                return false;
            }
        } else {
            logger.info("Email từ chối giáo viên sẽ được gửi đến: {} (chưa cấu hình mailSender)", email);
            logger.debug("Nội dung email: Đơn đăng ký giáo viên đã bị từ chối. Lý do: {}", rejectionReason);
            return true;
        }
    }
}

