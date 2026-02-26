package com.mycompany.sentry.controller;

import com.mycompany.sentry.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Locale;

/**
 * Controller riêng cho các trang view payment (không có /api prefix)
 */
@Controller
@RequestMapping("/payment")
@RequiredArgsConstructor
public class PaymentViewController {

    private final PaymentService paymentService;
    private final MessageSource messageSource;

    /**
     * Trang thành công sau khi thanh toán
     * GET /payment/success
     * Theo PayOS demo: Success page chỉ để hiển thị, logic xử lý đã được thực hiện trong webhook
     */
    @GetMapping("/success")
    public String paymentSuccessView(
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "id", required = false) String id,
            @RequestParam(value = "orderCode", required = false) String orderCodeStr,
            Model model,
            Locale locale) {
        String message = messageSource.getMessage("payment.success.title", null, locale);
        
        // Log để debug
        System.out.println("Payment success page - code: " + code + ", id: " + id + ", orderCode: " + orderCodeStr);
        
        // Xử lý orderCode có thể có dấu phẩy (format: 1,764,294,550)
        Long orderCode = null;
        if (orderCodeStr != null && !orderCodeStr.isEmpty()) {
            try {
                // Loại bỏ dấu phẩy và khoảng trắng
                String cleanedOrderCode = orderCodeStr.replace(",", "").replace(" ", "").trim();
                orderCode = Long.parseLong(cleanedOrderCode);
                System.out.println("Parsed orderCode: " + orderCode + " from: " + orderCodeStr);
            } catch (NumberFormatException e) {
                System.err.println("Error parsing orderCode: " + orderCodeStr);
                // Thử dùng id nếu có
                if (id != null && !id.isEmpty()) {
                    try {
                        String cleanedId = id.replace(",", "").replace(" ", "").trim();
                        orderCode = Long.parseLong(cleanedId);
                        System.out.println("Using id as orderCode: " + orderCode);
                    } catch (NumberFormatException e2) {
                        // Ignore
                    }
                }
            }
        } else if (id != null && !id.isEmpty()) {
            try {
                String cleanedId = id.replace(",", "").replace(" ", "").trim();
                orderCode = Long.parseLong(cleanedId);
                System.out.println("Using id as orderCode: " + orderCode);
            } catch (NumberFormatException e) {
                // Ignore
            }
        }
        
        // Hiển thị transaction code với format có dấu phẩy
        if (orderCode != null) {
            String displayCode = String.format("%,d", orderCode);
            message += " " + messageSource.getMessage("payment.success.transactionCode", 
                new Object[]{displayCode}, locale);
            
            // Thông báo: Logic đã được xử lý trong webhook
            // Nếu webhook chưa kích hoạt, có thể thử kích hoạt lại (fallback)
            try {
                boolean activated = paymentService.checkAndActivatePremium(orderCode, code);
                if (activated) {
                    message += " " + messageSource.getMessage("payment.success.activated", null, locale);
                } else {
                    message += " " + messageSource.getMessage("payment.success.processing", null, locale);
                }
            } catch (Exception e) {
                // Nếu có lỗi, vẫn hiển thị thông báo thành công
                // Webhook sẽ xử lý sau
                message += " " + messageSource.getMessage("payment.success.processing", null, locale);
                System.err.println("Error in fallback activation: " + e.getMessage());
            }
        } else {
            message = messageSource.getMessage("payment.success.message", null, locale);
        }
        
        model.addAttribute("message", message);
        return "Payment/success";
    }

    /**
     * Trang hủy thanh toán
     * GET /payment/cancel
     */
    @GetMapping("/cancel")
    public String paymentCancelView(
            @RequestParam(value = "code", required = false) String code,
            @RequestParam(value = "id", required = false) String id,
            @RequestParam(value = "orderCode", required = false) String orderCodeStr,
            @RequestParam(value = "status", required = false) String statusParam,
            Model model,
            Locale locale) {
        String message = messageSource.getMessage("payment.cancel.message", null, locale);
        
        // Xử lý orderCode có thể có dấu phẩy
        Long orderCode = null;
        if (orderCodeStr != null && !orderCodeStr.isEmpty()) {
            try {
                String cleanedOrderCode = orderCodeStr.replace(",", "").replace(" ", "").trim();
                orderCode = Long.parseLong(cleanedOrderCode);
            } catch (NumberFormatException e) {
                if (id != null && !id.isEmpty()) {
                    try {
                        String cleanedId = id.replace(",", "").replace(" ", "").trim();
                        orderCode = Long.parseLong(cleanedId);
                    } catch (NumberFormatException e2) {
                        // Ignore
                    }
                }
            }
        } else if (id != null && !id.isEmpty()) {
            try {
                String cleanedId = id.replace(",", "").replace(" ", "").trim();
                orderCode = Long.parseLong(cleanedId);
            } catch (NumberFormatException e) {
                // Ignore
            }
        }
        
        // Cập nhật status thành CANCELLED nếu có orderCode
        if (orderCode != null) {
            String displayCode = String.format("%,d", orderCode);
            message += " " + messageSource.getMessage("payment.cancel.transactionCode", new Object[]{displayCode}, locale);
            
            // Log thông tin từ URL
            System.out.println("🔄 [PaymentCancel] Cancel URL parameters - orderCode: " + orderCode + ", code: " + code + ", status: " + statusParam);
            
            // Cập nhật payment status thành CANCELLED
            try {
                System.out.println("🔄 [PaymentCancel] Attempting to update payment status to CANCELLED for orderCode: " + orderCode);
                boolean updated = paymentService.updatePaymentStatusToCancelled(orderCode, code);
                if (updated) {
                    System.out.println("✅ [PaymentCancel] Successfully updated payment status to CANCELLED for orderCode: " + orderCode);
                } else {
                    System.out.println("⚠️ [PaymentCancel] Failed to update payment status (payment not found or already PAID/COMPLETED) for orderCode: " + orderCode);
                }
            } catch (Exception e) {
                // Log lỗi nhưng vẫn hiển thị trang cancel
                System.err.println("❌ [PaymentCancel] Error updating payment status to CANCELLED: " + e.getMessage());
                e.printStackTrace();
            }
        } else {
            System.out.println("⚠️ [PaymentCancel] No orderCode found in cancel URL parameters");
        }
        
        model.addAttribute("message", message);
        return "Payment/cancel";
    }
}

