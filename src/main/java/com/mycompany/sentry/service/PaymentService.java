package com.mycompany.sentry.service;

import com.mycompany.sentry.dto.PaymentResponse;
import com.mycompany.sentry.entity.Payments;
import com.mycompany.sentry.entity.PremiumPlans;
import com.mycompany.sentry.entity.User;
import com.mycompany.sentry.repository.PaymentsRepository;
import com.mycompany.sentry.repository.PremiumPlansRepository;
import com.mycompany.sentry.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.CacheEvict;
import vn.payos.PayOS;
import java.util.Locale;
import java.util.Map;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PayOS payOS;
    private final PaymentsRepository paymentsRepository;
    private final PremiumPlansRepository premiumPlansRepository;
    private final UserRepository userRepository;
    private final PaymentProcessingService paymentProcessingService;

    @Autowired
    private MessageSource messageSource;

    @Value("${server.port:8080}")
    private String serverPort;

    @Value("${server.address:localhost}")
    private String serverAddress;

    /**
     * Tạo link thanh toán PayOS
     */
    @SuppressWarnings("null")
    @Transactional
    public PaymentResponse createPaymentLink(Integer planID, Integer userID, Locale locale) {
        try {
            // Lấy thông tin plan
            PremiumPlans plan = premiumPlansRepository.findById(planID)
                    .orElseThrow(() -> new IllegalArgumentException(
                            messageSource.getMessage("payment.premiumPlanNotFound", null, locale)));

            // Lấy thông tin user
            @SuppressWarnings("null")
            User user = userRepository.findById(userID)
                    .orElseThrow(() -> new IllegalArgumentException(
                            messageSource.getMessage("payment.userNotFound", null, locale)));

            // Tạo orderCode (sử dụng timestamp)
            Long orderCode = System.currentTimeMillis() / 1000;

            // Tính số tiền (PayOS nhận VNĐ)
            // Price trong DB đã là VNĐ (ví dụ: 99000.00), không cần nhân thêm
            BigDecimal price = plan.getPrice();
            // Chuyển BigDecimal sang Long (PayOS yêu cầu Long)
            Long amount = price.longValue();

            // Tạo payment link request
            String baseUrl = "http://" + serverAddress + ":" + serverPort;
            
            // PayOS yêu cầu description tối đa 25 ký tự
            String description = "Premium: " + plan.getPlanName();
            if (description.length() > 25) {
                description = description.substring(0, 22) + "...";
            }
            
            var paymentRequest = vn.payos.model.v2.paymentRequests.CreatePaymentLinkRequest.builder()
                    .orderCode(orderCode)
                    .amount(amount)
                    .description(description)
                    .cancelUrl(baseUrl + "/payment/cancel")
                    .returnUrl(baseUrl + "/payment/success")
                    .build();

            // Gọi PayOS API
            var paymentLink = payOS.paymentRequests().create(paymentRequest);

            // Lưu payment vào database với status PENDING
            Payments payment = new Payments();
            payment.setUser(user);
            payment.setPlan(plan);
            payment.setOrderCode(orderCode);
            payment.setStatus("PENDING");
            payment.setPaymentDate(LocalDateTime.now());
            // Snapshot plan info ngay thời điểm tạo giao dịch
            if (plan.getPrice() != null) {
                payment.setAmountPaid(plan.getPrice());
            }
            if (plan.getPlanName() != null) {
                payment.setPlanNameSnapshot(plan.getPlanName());
            }
            if (plan.getDurationInMonths() != null) {
                payment.setDurationSnapshot(plan.getDurationInMonths());
            }
            paymentsRepository.save(payment);

            // Lấy checkoutUrl từ paymentLink
            String checkoutUrl = null;
            try {
                // Thử lấy bằng reflection
                var method = paymentLink.getClass().getMethod("getCheckoutUrl");
                checkoutUrl = (String) method.invoke(paymentLink);
            } catch (Exception e) {
                // Nếu không có method, thử toString hoặc cách khác
                e.printStackTrace();
                throw new RuntimeException(
                        messageSource.getMessage("payment.checkoutUrlError", new Object[]{e.getMessage()}, locale));
            }

            return new PaymentResponse(
                    checkoutUrl,
                    orderCode,
                    messageSource.getMessage("payment.createLinkSuccess", null, locale),
                    true
            );

        } catch (Exception e) {
            e.printStackTrace();
            return new PaymentResponse(
                    null,
                    null,
                    messageSource.getMessage("payment.createLinkError", new Object[]{e.getMessage()}, locale),
                    false
            );
        }
    }

    /**
     * ⚡ OPTIMIZED: Verify webhook checksum (nhanh, không xử lý logic)
     * Chỉ verify checksum với PayOS SDK, không xử lý gì khác
     */
    public Object verifyWebhookChecksum(Object webhook) {
        try {
            return payOS.webhooks().verify(webhook);
        } catch (Exception e) {
            log.error("❌ [Webhook] Checksum verification failed: {}", e.getMessage());
            throw new RuntimeException("Webhook checksum verification failed", e);
        }
    }

    /**
     * Extract orderCode từ verified webhook data
     */
    public Long extractOrderCode(Object verifiedData) {
        return getLongValue(extractField(verifiedData, "orderCode"));
    }

    /**
     * Extract status từ verified webhook data
     */
    public String extractStatus(Object verifiedData) {
        Object statusObj = extractField(verifiedData, "status");
        return statusObj != null ? String.valueOf(statusObj) : null;
    }

    /**
     * Extract code từ verified webhook data
     */
    public String extractCode(Object verifiedData) {
        Object codeObj = extractField(verifiedData, "code");
        return codeObj != null ? String.valueOf(codeObj) : null;
    }

    /**
     * Extract field từ webhook data (hỗ trợ Map hoặc Object)
     */
    private Object extractField(Object verifiedData, String fieldName) {
        if (verifiedData instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> webhookMap = (Map<String, Object>) verifiedData;
            Object dataObj = webhookMap.get("data");
            if (dataObj instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> dataMap = (Map<String, Object>) dataObj;
                return dataMap.get(fieldName);
            }
            return webhookMap.get(fieldName);
        } else {
            // Thử reflection
            try {
                Object dataObj = verifiedData.getClass().getMethod("getData").invoke(verifiedData);
                if (dataObj != null) {
                    return dataObj.getClass().getMethod("get" + capitalize(fieldName)).invoke(dataObj);
                }
            } catch (Exception e) {
                try {
                    return verifiedData.getClass().getMethod("get" + capitalize(fieldName)).invoke(verifiedData);
                } catch (Exception e2) {
                    // Ignore
                }
            }
        }
        return null;
    }

    private String capitalize(String str) {
        if (str == null || str.isEmpty()) return str;
        return str.substring(0, 1).toUpperCase() + str.substring(1);
    }

    /**
     * Kiểm tra idempotency - payment đã PAID/COMPLETED và user đã có premiumExpiredAt > now chưa
     */
    public boolean isTransactionAlreadySuccess(Long orderCode) {
        Optional<Payments> paymentOpt = paymentsRepository.findByOrderCode(orderCode);
        if (paymentOpt.isEmpty()) {
            return false;
        }
        
        Payments payment = paymentOpt.get();
        String status = payment.getStatus();
        
        // Nếu đã PAID/COMPLETED, kiểm tra xem user đã có premiumExpiredAt và chưa hết hạn chưa
        if ("PAID".equals(status) || "COMPLETED".equals(status)) {
            User user = payment.getUser();
            if (user != null && user.getPremiumExpiredAt() != null) {
                return user.getPremiumExpiredAt().isAfter(java.time.LocalDateTime.now());
            }
        }
        
        return false;
    }

    /**
     * Queue webhook processing job (async)
     */
    public void queueWebhookProcessing(Long orderCode, String status, String code, String rawWebhookData) {
        paymentProcessingService.handleWebhookAsync(orderCode, status, code, rawWebhookData);
    }

    /**
     * Get payment status cho frontend polling
     */
    public String getPaymentStatus(Long orderCode) {
        Optional<Payments> paymentOpt = paymentsRepository.findByOrderCode(orderCode);
        if (paymentOpt.isPresent()) {
            String status = paymentOpt.get().getStatus();
            if ("PAID".equals(status) || "COMPLETED".equals(status)) {
                return "SUCCESS";
            } else if ("PENDING".equals(status)) {
                return "PENDING";
            } else {
                return "FAIL";
            }
        }
        
        return "PENDING"; // Default nếu chưa có
    }

    /**
     * @deprecated Sử dụng PaymentProcessingService.handleWebhookAsync() thay thế
     * Method này được giữ lại để backward compatibility
     */
    @Deprecated
    @Transactional
    public String handleWebhook(Object webhook) {
        try {
            System.out.println("Webhook received, processing...");
            
            // Xác minh webhook - PayOS SDK có thể trả về WebhookData object hoặc Map
            Object verifiedData = payOS.webhooks().verify(webhook);
            
            Long orderCode = null;
            String status = null;
            String code = null;
            
            // Xử lý linh hoạt: có thể là Map hoặc WebhookData object
            if (verifiedData instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> webhookMap = (Map<String, Object>) verifiedData;
                
                // Thử lấy từ data field (nếu có)
                Object dataObj = webhookMap.get("data");
                if (dataObj instanceof Map) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> dataMap = (Map<String, Object>) dataObj;
                    orderCode = getLongValue(dataMap.get("orderCode"));
                    status = String.valueOf(dataMap.get("status"));
                    code = String.valueOf(dataMap.get("code"));
                } else {
                    // Lấy trực tiếp từ webhookMap
                    orderCode = getLongValue(webhookMap.get("orderCode"));
                    status = String.valueOf(webhookMap.get("status"));
                    code = String.valueOf(webhookMap.get("code"));
                }
            } else {
                // Nếu là object, thử dùng reflection
                try {
                    Object dataObj = verifiedData.getClass().getMethod("getData").invoke(verifiedData);
                    if (dataObj != null) {
                        orderCode = getLongValue(dataObj.getClass().getMethod("getOrderCode").invoke(dataObj));
                        status = String.valueOf(dataObj.getClass().getMethod("getStatus").invoke(dataObj));
                        code = String.valueOf(dataObj.getClass().getMethod("getCode").invoke(dataObj));
                    }
                } catch (Exception e) {
                    // Thử getter trực tiếp
                    try {
                        orderCode = getLongValue(verifiedData.getClass().getMethod("getOrderCode").invoke(verifiedData));
                        status = String.valueOf(verifiedData.getClass().getMethod("getStatus").invoke(verifiedData));
                        code = String.valueOf(verifiedData.getClass().getMethod("getCode").invoke(verifiedData));
                    } catch (Exception e2) {
                        System.err.println("Could not extract data from webhook object: " + verifiedData.getClass().getName());
                        System.err.println("Webhook data: " + verifiedData.toString());
                    }
                }
            }
            
            if (orderCode == null) {
                System.err.println("ERROR: Could not extract orderCode from webhook");
                return "Error: Invalid webhook data - orderCode not found";
            }
            
            System.out.println("Webhook parsed - orderCode: " + orderCode + ", status: " + status + ", code: " + code);

            // Tìm payment theo orderCode
            Optional<Payments> paymentOpt = paymentsRepository.findByOrderCode(orderCode);
            if (paymentOpt.isEmpty()) {
                System.out.println("Payment not found for orderCode: " + orderCode);
                return "Payment not found";
            }

            Payments payment = paymentOpt.get();
            System.out.println("Found payment - current status: " + payment.getStatus() + ", userID: " + payment.getUser().getUserID());

            // Cập nhật status
            if (status != null && !status.isEmpty() && !"null".equals(status)) {
                payment.setStatus(status);
            }
            if (code != null && !code.isEmpty() && !"null".equals(code)) {
                payment.setResponseCode(code);
            }
            payment.setPaymentDate(LocalDateTime.now());
            paymentsRepository.save(payment);
            paymentsRepository.flush(); // Đảm bảo lưu ngay
            System.out.println("Updated payment status to: " + payment.getStatus());

            // ✅ KÍCH HOẠT PREMIUM TRONG WEBHOOK (nơi đáng tin cậy nhất)
            // Kiểm tra cả status từ webhook và status hiện tại trong DB
            String finalStatus = (status != null && !status.isEmpty() && !"null".equals(status)) 
                    ? status 
                    : payment.getStatus();
            
            if ("PAID".equals(finalStatus) || "COMPLETED".equals(finalStatus)) {
                System.out.println("Payment successful, activating premium for orderCode: " + orderCode);
                
                // Kiểm tra xem đã kích hoạt chưa (dùng User.premiumExpiredAt)
                User user = payment.getUser();
                boolean alreadyActivated = user != null 
                        && user.getPremiumExpiredAt() != null 
                        && user.getPremiumExpiredAt().isAfter(java.time.LocalDateTime.now());
                
                if (!alreadyActivated) {
                    try {
                        activateUserPremium(payment.getUser(), payment.getPlan(), payment);
                        System.out.println("✓ Premium activated successfully via webhook");
                    } catch (Exception e) {
                        System.err.println("❌ Error activating premium in webhook: " + e.getMessage());
                        e.printStackTrace();
                        // Không throw exception để webhook vẫn trả về OK
                    }
                } else {
                    System.out.println("Premium already activated for this user");
                }
            } else {
                System.out.println("Payment status is not PAID/COMPLETED: " + finalStatus + " for orderCode: " + orderCode);
            }

            return "OK";

        } catch (Exception e) {
            System.err.println("Error processing webhook: " + e.getMessage());
            e.printStackTrace();
            return "Error: " + e.getMessage();
        }
    }
    
    /**
     * Helper method để lấy Long value từ object
     */
    private Long getLongValue(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Long) return (Long) obj;
        if (obj instanceof Integer) return ((Integer) obj).longValue();
        if (obj instanceof Number) return ((Number) obj).longValue();
        try {
            String str = String.valueOf(obj);
            // Loại bỏ dấu phẩy nếu có
            str = str.replace(",", "").replace(" ", "").trim();
            return Long.parseLong(str);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Cập nhật payment status dựa trên returnUrl parameters
     * @param orderCode Mã đơn hàng
     * @param code Mã trả về từ PayOS (00 = thành công)
     * @return true nếu cập nhật thành công
     */
    @Transactional
    @CacheEvict(value = "summaryStats", allEntries = true)
    public boolean updatePaymentStatusFromReturnUrl(Long orderCode, String code) {
        try {
            Optional<Payments> paymentOpt = paymentsRepository.findByOrderCode(orderCode);
            if (paymentOpt.isEmpty()) {
                System.out.println("Payment not found for orderCode: " + orderCode);
                return false;
            }

            Payments payment = paymentOpt.get();
            
            // Nếu đã là PAID hoặc COMPLETED, không cần cập nhật
            if ("PAID".equals(payment.getStatus()) || "COMPLETED".equals(payment.getStatus())) {
                return true;
            }

            // Nếu code = "00" (PayOS success code), cập nhật status thành PAID
            if ("00".equals(code)) {
                payment.setStatus("PAID");
                payment.setResponseCode(code);
                payment.setPaymentDate(LocalDateTime.now());
                // Đảm bảo snapshot được lưu ngay cả khi chỉ có returnUrl (không có webhook)
                applySnapshotIfMissing(payment);
                paymentsRepository.save(payment);
                System.out.println("Updated payment status to PAID for orderCode: " + orderCode);
                return true;
            }
            
            return false;
        } catch (Exception e) {
            System.err.println("Error updating payment status: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Cập nhật payment status thành CANCELLED khi user hủy thanh toán
     * @param orderCode Mã đơn hàng
     * @param code Mã trả về từ PayOS (optional)
     * @return true nếu cập nhật thành công
     */
    @Transactional
    @CacheEvict(value = "summaryStats", allEntries = true)
    public boolean updatePaymentStatusToCancelled(Long orderCode, String code) {
        try {
            System.out.println("🔍 [updatePaymentStatusToCancelled] Looking for payment with orderCode: " + orderCode);
            Optional<Payments> paymentOpt = paymentsRepository.findByOrderCode(orderCode);
            if (paymentOpt.isEmpty()) {
                System.out.println("❌ [updatePaymentStatusToCancelled] Payment not found for orderCode: " + orderCode);
                return false;
            }

            Payments payment = paymentOpt.get();
            String currentStatus = payment.getStatus();
            System.out.println("📦 [updatePaymentStatusToCancelled] Found payment - current status: " + currentStatus + ", paymentID: " + payment.getPaymentID());
            
            // Nếu đã là PAID hoặc COMPLETED, không cập nhật (đã thanh toán thành công)
            if ("PAID".equals(currentStatus) || "COMPLETED".equals(currentStatus)) {
                System.out.println("⚠️ [updatePaymentStatusToCancelled] Payment already PAID/COMPLETED, not updating to CANCELLED for orderCode: " + orderCode);
                return false;
            }

            // Cập nhật status thành CANCELLED
            payment.setStatus("CANCELLED");
            if (code != null && !code.isEmpty() && !"null".equals(code)) {
                payment.setResponseCode(code);
            }
            payment.setPaymentDate(LocalDateTime.now());
            paymentsRepository.save(payment);
            paymentsRepository.flush();
            System.out.println("✅ [updatePaymentStatusToCancelled] Successfully updated payment status from '" + currentStatus + "' to 'CANCELLED' for orderCode: " + orderCode);
            return true;
        } catch (Exception e) {
            System.err.println("❌ [updatePaymentStatusToCancelled] Error updating payment status to CANCELLED: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Kiểm tra và kích hoạt premium nếu payment đã thành công nhưng chưa được kích hoạt
     * @param orderCode Mã đơn hàng
     * @param code Mã trả về từ PayOS (optional, nếu có sẽ cập nhật status)
     * @return true nếu đã kích hoạt thành công, false nếu không tìm thấy hoặc đã kích hoạt rồi
     */
    @Transactional
    public boolean checkAndActivatePremium(Long orderCode, String code) {
        try {
            // Cập nhật payment status từ returnUrl parameters nếu có
            if (code != null && !code.isEmpty()) {
                updatePaymentStatusFromReturnUrl(orderCode, code);
            }
            
            Optional<Payments> paymentOpt = paymentsRepository.findByOrderCode(orderCode);
            if (paymentOpt.isEmpty()) {
                System.out.println("Payment not found for orderCode: " + orderCode);
                return false;
            }

            Payments payment = paymentOpt.get();
            System.out.println("Checking payment status: " + payment.getStatus() + " for orderCode: " + orderCode);
            
            // Chỉ kích hoạt nếu payment đã thành công (PAID hoặc COMPLETED)
            if ("PAID".equals(payment.getStatus()) || "COMPLETED".equals(payment.getStatus())) {
                // Kiểm tra xem đã kích hoạt chưa (dùng User.premiumExpiredAt)
                User user = payment.getUser();
                boolean alreadyActivated = user != null 
                        && user.getPremiumExpiredAt() != null 
                        && user.getPremiumExpiredAt().isAfter(java.time.LocalDateTime.now());
                
                if (!alreadyActivated) {
                    System.out.println("Activating premium for user: " + payment.getUser().getUserID() + ", plan: " + payment.getPlan().getPlanID());
                    activateUserPremium(payment.getUser(), payment.getPlan(), payment);
                    System.out.println("Premium activated successfully");
                    return true;
                } else {
                    System.out.println("Premium already activated for this user and plan");
                }
            } else {
                System.out.println("Payment status is not PAID or COMPLETED: " + payment.getStatus());
            }
            return false;
        } catch (Exception e) {
            System.err.println("Error in checkAndActivatePremium: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Kích hoạt premium cho user
     * Cập nhật User.roleID và User.premiumExpiredAt
     * 
     * ✅ THEO CHUẨN SUBSCRIPTION QUỐC TẾ (Stripe, Apple, Google, Netflix):
     * - Thời gian hết hạn = thời điểm thanh toán (paymentDate) + thời hạn gói (durationSnapshot)
     * - GIỮ NGUYÊN giờ/phút/giây của thời điểm thanh toán
     */
    private void activateUserPremium(User user, PremiumPlans plan, Payments payment) {
        try {
            System.out.println("=== Starting premium activation ===");
            System.out.println("UserID: " + user.getUserID() + ", PlanID: " + plan.getPlanID());
            
            // ✅ Lấy thời điểm thanh toán từ Payments (giữ nguyên giờ/phút/giây)
            LocalDateTime paymentDate = payment.getPaymentDate();
            if (paymentDate == null) {
                paymentDate = LocalDateTime.now();
                System.out.println("⚠️ PaymentDate is null, using current time");
            }
            
            // ✅ Lấy duration từ snapshot (đảm bảo immutable)
            Integer durationMonths = payment.getDurationSnapshot();
            if (durationMonths == null || durationMonths <= 0) {
                durationMonths = plan.getDurationInMonths() != null ? plan.getDurationInMonths() : 1;
                System.out.println("⚠️ DurationSnapshot is invalid, using plan duration: " + durationMonths);
            }
            
            // ✅ Tính ngày hết hạn - CỘNG DỒN nếu user đã có premium còn hạn
            LocalDateTime currentExpiredAt = user.getPremiumExpiredAt();
            LocalDateTime now = LocalDateTime.now();
            LocalDateTime expiredAt;
            
            if (currentExpiredAt != null && currentExpiredAt.isAfter(now)) {
                // User đã có premium còn hạn → CỘNG DỒN thời gian
                expiredAt = currentExpiredAt.plusMonths(durationMonths);
                System.out.println("➕ User already has active premium, extending: " + currentExpiredAt + " + " + durationMonths + " months = " + expiredAt);
            } else {
                // User chưa có premium hoặc đã hết hạn → Tính từ paymentDate
                expiredAt = paymentDate.plusMonths(durationMonths);
                System.out.println("📅 New premium subscription: " + paymentDate + " + " + durationMonths + " months = " + expiredAt);
            }

            // // ✅ SỬA THÀNH (để test 1 phút):
            // LocalDateTime expiredAt = (currentExpiredAt != null && currentExpiredAt.isAfter(now)) 
            //     ? currentExpiredAt.plusMinutes(1) 
            //     : paymentDate.plusMinutes(1);

            // ✅ Cập nhật User: roleID và premiumExpiredAt
            // ⚠️ QUAN TRỌNG: Giữ nguyên roleID nếu user là TEACHER (3) hoặc ADMIN (4)
            // Chỉ đổi roleID từ FREE_USER (1) sang PREMIUM_USER (2)
            final Integer userId = user.getUserID();
            Integer oldRoleID = user.getRoleID();
            Integer newRoleID = oldRoleID;
            
            // Chỉ đổi role nếu user là FREE_USER (1)
            if (oldRoleID != null && oldRoleID.equals(1)) {  // ROLE_FREE_USER
                newRoleID = 2;  // ROLE_PREMIUM_USER
                user.setRoleID(newRoleID);
                System.out.println("🔄 Upgrading role from FREE_USER (1) to PREMIUM_USER (2) for userID: " + userId);
            } else {
                // Giữ nguyên role cho TEACHER (3) và ADMIN (4) và PREMIUM_USER (2)
                System.out.println("ℹ️ Keeping existing roleID: " + oldRoleID + " for userID: " + userId + " (TEACHER/ADMIN/PREMIUM_USER)");
            }
            
            user.setPremiumExpiredAt(expiredAt);  // Lưu ngày hết hạn vào User (đã cộng dồn nếu cần)
            userRepository.save(user);
            userRepository.flush(); // ✅ Đảm bảo lưu ngay vào database
            System.out.println("✓ Updated user - userID: " + userId + ", roleID: " + newRoleID + " (unchanged), premiumExpiredAt: " + expiredAt);
            
            // Verify the update bằng cách query lại từ database
            User savedUser = userRepository.findById(userId).orElse(null);
            if (savedUser != null) {
                System.out.println("✓ Verified: User roleID: " + savedUser.getRoleID() + ", premiumExpiredAt: " + savedUser.getPremiumExpiredAt());
                if (!savedUser.getRoleID().equals(2)) {
                    System.err.println("⚠ WARNING: User roleID was not updated correctly! Expected: 2, Got: " + savedUser.getRoleID());
                }
            } else {
                System.err.println("⚠ ERROR: User not found after save!");
            }
            
            System.out.println("=== Premium activation completed ===");

        } catch (Exception e) {
            System.err.println("❌ Error activating premium: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Lỗi khi kích hoạt premium: " + e.getMessage());
        }
    }
    
    /**
     * Kiểm tra và kích hoạt premium cho tất cả payment đã PAID/COMPLETED nhưng user chưa có premiumExpiredAt
     * Method này dùng để fix các payment đã thành công nhưng chưa được kích hoạt premium
     * @return Số lượng user đã được kích hoạt premium
     */
    @Transactional
    public int activatePremiumForPaidPayments() {
        try {
            System.out.println("=== Checking for paid payments without premium activation ===");
            
            // Tìm tất cả payment có status PAID hoặc COMPLETED
            List<Payments> paidPayments = paymentsRepository.findByPaidStatus();
            System.out.println("Found " + paidPayments.size() + " paid/completed payments");
            
            int activatedCount = 0;
            int alreadyActivatedCount = 0;
            int errorCount = 0;
            
            for (Payments payment : paidPayments) {
                try {
                    Integer userId = payment.getUser().getUserID();
                    Integer planId = payment.getPlan().getPlanID();
                    
                    // Kiểm tra xem đã kích hoạt chưa (dùng User.premiumExpiredAt)
                    User user = payment.getUser();
                    boolean alreadyActivated = user != null 
                            && user.getPremiumExpiredAt() != null 
                            && user.getPremiumExpiredAt().isAfter(java.time.LocalDateTime.now());
                    
                    if (!alreadyActivated) {
                        System.out.println("Activating premium for payment orderCode: " + payment.getOrderCode() 
                                + ", userID: " + userId + ", planID: " + planId);
                        applySnapshotIfMissing(payment);
                        activateUserPremium(payment.getUser(), payment.getPlan(), payment);
                        activatedCount++;
                    } else {
                        alreadyActivatedCount++;
                    }
                } catch (Exception e) {
                    System.err.println("Error activating premium for payment orderCode: " + payment.getOrderCode() 
                            + " - " + e.getMessage());
                    errorCount++;
                }
            }
            
            System.out.println("=== Activation summary ===");
            System.out.println("Total paid payments: " + paidPayments.size());
            System.out.println("Newly activated: " + activatedCount);
            System.out.println("Already activated: " + alreadyActivatedCount);
            System.out.println("Errors: " + errorCount);
            System.out.println("=== Completed ===");
            
            return activatedCount;
        } catch (Exception e) {
            System.err.println("Error in activatePremiumForPaidPayments: " + e.getMessage());
            e.printStackTrace();
            return 0;
        }
    }

    private void applySnapshotIfMissing(Payments payment) {
        if (payment == null) {
            return;
        }

        boolean needsAmount = payment.getAmountPaid() == null || payment.getAmountPaid().compareTo(BigDecimal.ZERO) <= 0;
        boolean needsPlanName = payment.getPlanNameSnapshot() == null || payment.getPlanNameSnapshot().isBlank();
        boolean needsDuration = payment.getDurationSnapshot() == null || payment.getDurationSnapshot() <= 0;

        if (!needsAmount && !needsPlanName && !needsDuration) {
            return;
        }

        try {
            PremiumPlans currentPlan = payment.getPlan();
            PremiumPlans plan = null;

            if (currentPlan != null && currentPlan.getPlanID() != null) {
                plan = premiumPlansRepository.findById(currentPlan.getPlanID()).orElse(currentPlan);
            } else {
                plan = currentPlan;
            }

            if (plan == null) {
                log.warn("⚠️ [Snapshot] Cannot apply snapshot - plan not found for payment {}", payment.getPaymentID());
                return;
            }

            if (needsAmount) {
                payment.setAmountPaid(plan.getPrice() != null ? plan.getPrice() : BigDecimal.ZERO);
            }
            if (needsPlanName) {
                payment.setPlanNameSnapshot(plan.getPlanName() != null ? plan.getPlanName() : "");
            }
            if (needsDuration) {
                payment.setDurationSnapshot(plan.getDurationInMonths() != null ? plan.getDurationInMonths() : 1);
            }

            paymentsRepository.save(payment);
            paymentsRepository.flush();
            log.info("🧾 [Snapshot] Backfilled snapshot for payment {} - amount: {}, plan: {}, duration: {}",
                    payment.getPaymentID(),
                    payment.getAmountPaid(),
                    payment.getPlanNameSnapshot(),
                    payment.getDurationSnapshot());
        } catch (Exception ex) {
            log.error("❌ [Snapshot] Error applying snapshot for payment {}", payment.getPaymentID(), ex);
        }
    }
}

