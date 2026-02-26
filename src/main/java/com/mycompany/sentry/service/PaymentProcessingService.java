package com.mycompany.sentry.service;

import com.mycompany.sentry.entity.Payments;
import com.mycompany.sentry.entity.PremiumPlans;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.PaymentsRepository;
import com.mycompany.sentry.repository.PremiumPlansRepository;
import com.mycompany.sentry.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Service xử lý payment processing trong background
 * Tách biệt hoàn toàn khỏi webhook controller để đảm bảo response nhanh
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentProcessingService {

    private final PaymentsRepository paymentsRepository;
    private final UserRepository userRepository;
    private final PremiumPlansRepository premiumPlansRepository;

    /**
     * Xử lý webhook trong background (async)
     * Method này được gọi từ webhook controller sau khi verify checksum
     * 
     * @param orderCode Mã đơn hàng từ PayOS
     * @param status Status từ PayOS (PAID, COMPLETED, CANCELLED, etc.)
     * @param code Response code từ PayOS
     * @param rawWebhookData Raw webhook data để lưu log (optional)
     */
    @Async("webhookExecutor")
    @Transactional
    @CacheEvict(value = "summaryStats", allEntries = true)
    public void handleWebhookAsync(Long orderCode, String status, String code, String rawWebhookData) {
        long startTime = System.currentTimeMillis();
        log.info("🔄 [WebhookAsync] Processing orderCode: {}, status: {}, code: {}", orderCode, status, code);
        
        try {
            // 1. Tìm payment trong database
            Optional<Payments> paymentOpt = paymentsRepository.findByOrderCode(orderCode);
            if (paymentOpt.isEmpty()) {
                log.error("❌ [WebhookAsync] Payment not found for orderCode: {}", orderCode);
                return;
            }

            Payments payment = paymentOpt.get();
            Integer userId = payment.getUser().getUserID();
            Integer planId = payment.getPlan().getPlanID();

            log.info("📦 [WebhookAsync] Found payment - userID: {}, planID: {}, currentStatus: {}", 
                    userId, planId, payment.getStatus());

            // 2. Kiểm tra idempotency - nếu đã PAID/COMPLETED và user đã có premiumExpiredAt > now thì bỏ qua
            String currentStatus = payment.getStatus();
            if (("PAID".equals(currentStatus) || "COMPLETED".equals(currentStatus))) {
                User currentUser = payment.getUser();
                // Kiểm tra xem user đã có premiumExpiredAt và chưa hết hạn chưa
                boolean alreadyActivated = currentUser.getPremiumExpiredAt() != null 
                        && currentUser.getPremiumExpiredAt().isAfter(LocalDateTime.now());
                
                if (alreadyActivated) {
                    log.info("✅ [WebhookAsync] Payment {} already processed (PAID/COMPLETED + user already has active premium), skipping", orderCode);
                    return;
                }
            }

            // 3. Cập nhật Payments table
            if (status != null && !status.isEmpty() && !"null".equals(status)) {
                payment.setStatus(status);
            }
            if (code != null && !code.isEmpty() && !"null".equals(code)) {
                payment.setResponseCode(code);
            }
            payment.setPaymentDate(LocalDateTime.now());

            // 4. Xử lý kích hoạt premium nếu thanh toán thành công
            String finalStatus = (status != null && !status.isEmpty() && !"null".equals(status)) 
                    ? status 
                    : payment.getStatus();

            boolean isSuccessful = "PAID".equals(finalStatus) || "COMPLETED".equals(finalStatus);
            if (isSuccessful) {
                log.info("💰 [WebhookAsync] Payment successful, activating premium for orderCode: {}", orderCode);
                applyPlanSnapshot(payment);
                
                // Kiểm tra xem đã kích hoạt chưa (idempotency check - dùng User.premiumExpiredAt)
                User currentUser = payment.getUser();
                boolean alreadyActivated = currentUser.getPremiumExpiredAt() != null 
                        && currentUser.getPremiumExpiredAt().isAfter(LocalDateTime.now());

                if (!alreadyActivated) {
                    activateUserPremium(payment.getUser(), payment.getPlan(), payment);
                    log.info("✅ [WebhookAsync] Premium activated successfully for userID: {}", userId);
                } else {
                    log.info("ℹ️ [WebhookAsync] Premium already activated for userID: {}", userId);
                }
            } else {
                log.warn("⚠️ [WebhookAsync] Payment status is not PAID/COMPLETED: {} for orderCode: {}", 
                        finalStatus, orderCode);
            }

            paymentsRepository.save(payment);
            paymentsRepository.flush();
            log.info("💾 [WebhookAsync] Persisted payment - status: {}, amountPaid: {}", payment.getStatus(), payment.getAmountPaid());

            long duration = System.currentTimeMillis() - startTime;
            log.info("✅ [WebhookAsync] Completed processing orderCode: {} in {}ms", orderCode, duration);

        } catch (Exception e) {
            log.error("❌ [WebhookAsync] Error processing webhook for orderCode: {}", orderCode, e);
        }
    }


    /**
     * Kích hoạt premium cho user
     * Cập nhật User.roleID và User.premiumExpiredAt
     * 
     * ✅ THEO CHUẨN SUBSCRIPTION QUỐC TẾ (Stripe, Apple, Google, Netflix):
     * - Thời gian hết hạn = thời điểm thanh toán (paymentDate) + thời hạn gói (durationSnapshot)
     * - GIỮ NGUYÊN giờ/phút/giây của thời điểm thanh toán
     * - KHÔNG dùng 00:00, KHÔNG rút ngắn thời gian, KHÔNG hardcode +30 days
     * - PHẢI dùng: paymentDate.plusMonths(durationSnapshot)
     */
    private void activateUserPremium(User user, PremiumPlans plan, Payments payment) {
        try {
            log.info("🎯 [WebhookAsync] Starting premium activation - userID: {}, planID: {}", 
                    user.getUserID(), plan.getPlanID());
            
            // ✅ Lấy thời điểm thanh toán từ Payments (giữ nguyên giờ/phút/giây)
            LocalDateTime paymentDate = payment.getPaymentDate();
            if (paymentDate == null) {
                paymentDate = LocalDateTime.now();
                log.warn("⚠️ [WebhookAsync] PaymentDate is null, using current time for userID: {}", user.getUserID());
            }
            
            // ✅ Lấy duration từ snapshot (đảm bảo immutable)
            Integer durationMonths = payment.getDurationSnapshot();
            if (durationMonths == null || durationMonths <= 0) {
                durationMonths = plan.getDurationInMonths() != null ? plan.getDurationInMonths() : 1;
                log.warn("⚠️ [WebhookAsync] DurationSnapshot is invalid, using plan duration: {} for userID: {}", 
                        durationMonths, user.getUserID());
            }
            
            // ✅ Tính ngày hết hạn - CỘNG DỒN nếu user đã có premium còn hạn
            LocalDateTime currentExpiredAt = user.getPremiumExpiredAt();
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime expiredAt;
            
            if (currentExpiredAt != null && currentExpiredAt.isAfter(now)) {
                // User đã có premium còn hạn → CỘNG DỒN thời gian
                expiredAt = currentExpiredAt.plusMonths(durationMonths);
                log.info("➕ [WebhookAsync] User already has active premium, extending: {} + {} months = {}", 
                        currentExpiredAt, durationMonths, expiredAt);
            } else {
                // User chưa có premium hoặc đã hết hạn → Tính từ paymentDate
                expiredAt = paymentDate.plusMonths(durationMonths);
                log.info("📅 [WebhookAsync] New premium subscription: {} + {} months = {}", 
                        paymentDate, durationMonths, expiredAt);
            }

//             // ✅ SỬA THÀNH (để test 1 phút):
// LocalDateTime expiredAt = (currentExpiredAt != null && currentExpiredAt.isAfter(now)) 
//     ? currentExpiredAt.plusMinutes(1) 
//     : paymentDate.plusMinutes(1);
            
            log.info("📅 [WebhookAsync] Payment date: {}, Duration: {} months, Final expired at: {}", 
                    paymentDate, durationMonths, expiredAt);

            // ✅ Cập nhật User: roleID và premiumExpiredAt (theo chuẩn subscription quốc tế)
            // ⚠️ QUAN TRỌNG: Giữ nguyên roleID nếu user là TEACHER (3) hoặc ADMIN (4)
            // Chỉ đổi roleID từ FREE_USER (1) sang PREMIUM_USER (2)
            final Integer userId = user.getUserID();
            Integer oldRoleID = user.getRoleID();
            Integer newRoleID = oldRoleID;
            
            // Chỉ đổi role nếu user là FREE_USER (1)
            if (oldRoleID != null && oldRoleID.equals(1)) {  // ROLE_FREE_USER
                newRoleID = 2;  // ROLE_PREMIUM_USER
                user.setRoleID(newRoleID);
                log.info("🔄 [WebhookAsync] Upgrading role from FREE_USER (1) to PREMIUM_USER (2) for userID: {}", userId);
            } else {
                // Giữ nguyên role cho TEACHER (3) và ADMIN (4)
                log.info("ℹ️ [WebhookAsync] Keeping existing roleID: {} for userID: {} (TEACHER/ADMIN/PREMIUM_USER)", oldRoleID, userId);
            }
            
            user.setPremiumExpiredAt(expiredAt);  // Lưu ngày hết hạn vào User (đã cộng dồn nếu cần)
            userRepository.save(user);
            userRepository.flush();
            log.info("✅ [WebhookAsync] Updated user - userID: {}, roleID: {} (unchanged), premiumExpiredAt: {}", 
                    userId, newRoleID, expiredAt);
            
            // Verify
            User savedUser = userRepository.findById(userId).orElse(null);
            if (savedUser != null) {
                log.info("✅ [WebhookAsync] Verified: User roleID: {}, premiumExpiredAt: {} for userID: {}", 
                        savedUser.getRoleID(), savedUser.getPremiumExpiredAt(), userId);
            } else {
                log.error("❌ [WebhookAsync] WARNING: User not found after save for userID: {}", userId);
            }

        } catch (Exception e) {
            log.error("❌ [WebhookAsync] Error activating premium for userID: {}", user.getUserID(), e);
            throw new RuntimeException("Lỗi khi kích hoạt premium: " + e.getMessage(), e);
        }
    }
    private void applyPlanSnapshot(Payments payment) {
        try {
            PremiumPlans planRef = payment.getPlan();
            PremiumPlans plan = null;

            if (planRef != null && planRef.getPlanID() != null) {
                plan = premiumPlansRepository.findById(planRef.getPlanID()).orElse(planRef);
            } else if (planRef != null) {
                plan = planRef;
            }

            if (plan == null) {
                log.warn("⚠️ [WebhookAsync] Cannot apply snapshot - plan not found for payment {}", payment.getPaymentID());
                return;
            }

            payment.setAmountPaid(plan.getPrice() != null ? plan.getPrice() : BigDecimal.ZERO);
            payment.setPlanNameSnapshot(plan.getPlanName() != null ? plan.getPlanName() : "");
            payment.setDurationSnapshot(
                    plan.getDurationInMonths() != null ? plan.getDurationInMonths() : 1);

            log.info("🧾 [WebhookAsync] Snapshot applied - amount: {}, plan: {}, duration: {}",
                    payment.getAmountPaid(),
                    payment.getPlanNameSnapshot(),
                    payment.getDurationSnapshot());
        } catch (Exception e) {
            log.error("❌ [WebhookAsync] Error applying snapshot for payment {}", payment.getPaymentID(), e);
        }
    }
}

