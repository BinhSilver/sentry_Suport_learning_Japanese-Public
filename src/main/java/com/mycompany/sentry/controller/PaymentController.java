package com.mycompany.sentry.controller;

import com.mycompany.sentry.dto.CreatePaymentRequest;
import com.mycompany.sentry.dto.PaymentResponse;
import com.mycompany.sentry.security.CustomUserDetails;
import com.mycompany.sentry.service.PaymentService;
import com.mycompany.sentry.util.ResponseUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Controller
@RequestMapping("/api/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;
    private final MessageSource messageSource;

    /**
     * Tạo link thanh toán PayOS
     * POST /api/payment/create
     */
    @PostMapping("/create")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> createPayment(
            @Valid @RequestBody CreatePaymentRequest request,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            Locale locale) {

        if (userDetails == null) {
            return ResponseEntity.status(401)
                    .body(ResponseUtil.error(messageSource.getMessage("payment.loginRequired", null, locale)));
        }

        PaymentResponse response = paymentService.createPaymentLink(
                request.getPlanID(),
                userDetails.getUser().getUserID(),
                locale
        );

        if (response.isSuccess()) {
            return ResponseEntity.ok(ResponseUtil.success(
                    response.getMessage(),
                    Map.of(
                            "checkoutUrl", response.getCheckoutUrl(),
                            "orderCode", response.getOrderCode()
                    )
            ));
        } else {
            return ResponseEntity.badRequest()
                    .body(ResponseUtil.error(response.getMessage()));
        }
    }

    /**
     * Webhook từ PayOS để xử lý kết quả thanh toán
     * POST /api/payment/webhook
     * 
     * ⚡ OPTIMIZED: Controller chỉ verify checksum và queue job
     * Tất cả logic nặng được xử lý async trong background
     * Đảm bảo response < 100ms để không bị PayOS timeout
     */
    @PostMapping("/webhook")
    @ResponseBody
    public ResponseEntity<Map<String, String>> handleWebhook(@RequestBody Object webhook) {
        long startTime = System.currentTimeMillis();
        
        try {
            // 1. Verify checksum với PayOS SDK (tối ưu, không log payload lớn)
            Object verifiedData = paymentService.verifyWebhookChecksum(webhook);
            
            // 2. Extract orderCode, status, code (nhanh)
            Long orderCode = paymentService.extractOrderCode(verifiedData);
            String status = paymentService.extractStatus(verifiedData);
            String code = paymentService.extractCode(verifiedData);
            
            if (orderCode == null) {
                log.error("❌ [Webhook] Invalid webhook - orderCode not found");
                return ResponseEntity.badRequest()
                        .body(Map.of("code", "ERROR", "message", "Invalid webhook data"));
            }
            
            // 3. Kiểm tra idempotency - nếu đã SUCCESS thì return ngay
            if (paymentService.isTransactionAlreadySuccess(orderCode)) {
                log.info("✅ [Webhook] Transaction {} already SUCCESS, returning OK", orderCode);
                long duration = System.currentTimeMillis() - startTime;
                log.info("⚡ [Webhook] Response time: {}ms", duration);
                return ResponseEntity.ok(Map.of("code", "SUCCESS", "message", "Already processed"));
            }
            
            // 4. Queue background job (không chờ kết quả)
            String rawWebhookData = null;
            try {
                // Chỉ lưu raw data nếu nhỏ (tối ưu log)
                if (webhook instanceof String) {
                    String webhookStr = (String) webhook;
                    if (webhookStr.length() <= 500) {
                        rawWebhookData = webhookStr;
                    }
                }
            } catch (Exception e) {
                // Ignore - không cần raw data nếu parse lỗi
            }
            
            paymentService.queueWebhookProcessing(orderCode, status, code, rawWebhookData);
            
            long duration = System.currentTimeMillis() - startTime;
            log.info("⚡ [Webhook] Queued processing for orderCode: {} in {}ms", orderCode, duration);
            
            // 5. Return OK ngay lập tức (< 100ms)
            return ResponseEntity.ok(Map.of("code", "SUCCESS"));
            
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("❌ [Webhook] Error in {}ms: {}", duration, e.getMessage());
            // Không log stack trace để tránh log quá nhiều
            return ResponseEntity.badRequest()
                    .body(Map.of("code", "ERROR", "message", "Webhook verification failed"));
        }
    }
    
    /**
     * API để frontend polling payment status
     * GET /api/payment/status?orderCode=xxxx
     * Trả về SUCCESS / PENDING / FAIL
     */
    @GetMapping("/status")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getPaymentStatus(
            @RequestParam("orderCode") Long orderCode) {
        try {
            String status = paymentService.getPaymentStatus(orderCode);
            return ResponseEntity.ok(ResponseUtil.success(
                    "Payment status retrieved",
                    Map.of("orderCode", orderCode, "status", status)
            ));
        } catch (Exception e) {
            log.error("Error getting payment status for orderCode: {}", orderCode, e);
            return ResponseEntity.badRequest()
                    .body(ResponseUtil.error("Error: " + e.getMessage()));
        }
    }
    
    /**
     * Endpoint để kích hoạt premium cho tất cả payment đã PAID nhưng user chưa có premiumExpiredAt
     * GET /api/payment/activate-premium-for-paid
     * Dùng để fix các payment đã thành công nhưng chưa được kích hoạt premium
     */
    @GetMapping("/activate-premium-for-paid")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> activatePremiumForPaidPayments() {
        try {
            int activatedCount = paymentService.activatePremiumForPaidPayments();
            return ResponseEntity.ok(ResponseUtil.success(
                    "Activated premium for " + activatedCount + " users",
                    Map.of("activatedCount", activatedCount)
            ));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest()
                    .body(ResponseUtil.error("Error: " + e.getMessage()));
        }
    }

}

