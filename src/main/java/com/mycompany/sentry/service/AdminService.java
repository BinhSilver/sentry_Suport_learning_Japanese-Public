package com.mycompany.sentry.service;

import com.mycompany.sentry.dto.PaymentCountsDTO;
import com.mycompany.sentry.dto.PaymentListItemDTO;
import com.mycompany.sentry.dto.SummaryStatsDTO;
import com.mycompany.sentry.dto.TimeSeriesDTO;
import com.mycompany.sentry.entity.Payments;
import com.mycompany.sentry.repository.PaymentsRepository;
import com.mycompany.sentry.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.Arrays;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminService {

    private final UserRepository userRepository;
    private final PaymentsRepository paymentsRepository;

    @Cacheable("summaryStats")
    public SummaryStatsDTO getSummaryStats() {
        long totalUsers = userRepository.count();
        var totalRevenue = paymentsRepository.getTotalRevenue();
        int premiumThisMonth = paymentsRepository.countPremiumThisMonth();

        long successfulPayments = paymentsRepository.countSuccessfulPayments();
        long failedPayments = paymentsRepository.countFailedPayments();
        long pendingPayments = paymentsRepository.countPendingPayments();

        return new SummaryStatsDTO(
                totalUsers,
                totalRevenue,
                premiumThisMonth,
                successfulPayments,
                failedPayments,
                pendingPayments
        );
    }

    @Cacheable(value = "userRegistrations", key = "#period")
    public List<TimeSeriesDTO> getUserRegistrations(String period) {
        return switch (period) {
            case "year" -> userRepository.countUsersByYear();
            default -> userRepository.countUsersByMonth();
        };
    }

    @Cacheable(value = "revenueGrowth", key = "#period")
    public List<TimeSeriesDTO> getRevenueGrowth(String period) {
        return switch (period) {
            case "year" -> paymentsRepository.sumRevenueByYear();
            default -> paymentsRepository.sumRevenueByMonth();
        };
    }

    /**
     * Get paginated list of payments
     */
    public Page<PaymentListItemDTO> getPayments(Pageable pageable) {
        Page<Payments> paymentsPage = paymentsRepository.findAllByOrderByPaymentDateDesc(pageable);
        return paymentsPage.map(this::toPaymentListItem);
    }

    /**
     * Get paginated list of payments filtered by orderCode
     */
    public Page<PaymentListItemDTO> getPayments(Pageable pageable, Long orderCode) {
        Page<Payments> paymentsPage;
        if (orderCode != null) {
            paymentsPage = paymentsRepository.findByOrderCodeOrderByPaymentDateDesc(orderCode, pageable);
        } else {
            paymentsPage = paymentsRepository.findAllByOrderByPaymentDateDesc(pageable);
        }
        return paymentsPage.map(this::toPaymentListItem);
    }

    /**
     * Get payment counts by time period (month or year) grouped by status
     * @param period - "month" or "year"
     * @return List of PaymentCountsDTO
     */
    @Cacheable(value = "paymentCounts", key = "#period")
    public List<PaymentCountsDTO> getPaymentCounts(String period) {
        List<Object[]> rawData;
        if ("year".equals(period)) {
            rawData = paymentsRepository.countPaymentsByYearRaw();
        } else {
            rawData = paymentsRepository.countPaymentsByMonthRaw();
        }

        System.out.println("📊 [getPaymentCounts] Period: " + period + ", Raw data size: " + (rawData != null ? rawData.size() : 0));

        if (rawData == null || rawData.isEmpty()) {
            System.out.println("⚠️ [getPaymentCounts] No data found for period: " + period);
            return new ArrayList<>();
        }

        // Group by period and aggregate by status
        Map<String, PaymentCountsDTO> periodMap = new LinkedHashMap<>();

        for (Object[] row : rawData) {
            if (row == null || row.length < 3) {
                System.out.println("⚠️ [getPaymentCounts] Invalid row data: " + Arrays.toString(row));
                continue;
            }
            
            String periodKey;
            try {
                if ("year".equals(period)) {
                    if (row[0] == null) continue;
                    periodKey = String.valueOf((Integer) row[0]);
                } else {
                    if (row[0] == null) continue;
                    periodKey = (String) row[0];
                }
            } catch (Exception e) {
                System.err.println("❌ [getPaymentCounts] Error parsing period: " + e.getMessage() + ", row: " + Arrays.toString(row));
                continue;
            }
            
            String status = row[1] != null ? (String) row[1] : "UNKNOWN";
            Long count = 0L;
            try {
                if (row[2] != null) {
                    count = ((Number) row[2]).longValue();
                }
            } catch (Exception e) {
                System.err.println("❌ [getPaymentCounts] Error parsing count: " + e.getMessage() + ", row: " + Arrays.toString(row));
                continue;
            }

            System.out.println("📈 [getPaymentCounts] Processing - Period: " + periodKey + ", Status: " + status + ", Count: " + count);

            PaymentCountsDTO dto = periodMap.computeIfAbsent(periodKey, k -> new PaymentCountsDTO(k, 0L, 0L, 0L));

            // Categorize by status
            if ("PAID".equals(status) || "COMPLETED".equals(status)) {
                dto.setSuccessful(dto.getSuccessful() + count);
            } else if ("PENDING".equals(status)) {
                dto.setPending(dto.getPending() + count);
            } else {
                dto.setFailed(dto.getFailed() + count);
            }
        }

        List<PaymentCountsDTO> result = new ArrayList<>(periodMap.values());
        System.out.println("✅ [getPaymentCounts] Returning " + result.size() + " periods");
        return result;
    }

    private PaymentListItemDTO toPaymentListItem(Payments payment) {
        String planNameSnapshot = payment.getPlanNameSnapshot();
        String planName = (planNameSnapshot != null && !planNameSnapshot.isBlank())
                ? planNameSnapshot
                : (payment.getPlan() != null ? payment.getPlan().getPlanName() : "N/A");

        BigDecimal amountPaid = payment.getAmountPaid();
        BigDecimal price;
        
        if (amountPaid != null && amountPaid.compareTo(BigDecimal.ZERO) > 0) {
            // ✅ Ưu tiên snapshot (Payment Snapshot Pattern)
            price = amountPaid;
        } else {
            // ⚠️ Fallback chỉ khi snapshot = null hoặc 0 (dữ liệu cũ/lỗi)
            // Log warning để admin biết cần backfill snapshot data
            log.warn("⚠️ Payment {} has amountPaid = 0/null, using plan price as fallback. " +
                    "This violates Payment Snapshot Pattern. Please backfill snapshot data.",
                    payment.getPaymentID());
            price = (payment.getPlan() != null ? payment.getPlan().getPrice() : BigDecimal.ZERO);
        }

        return new PaymentListItemDTO(
                payment.getPaymentID(),
                payment.getOrderCode(),
                payment.getUser() != null ? payment.getUser().getFullName() : "N/A",
                payment.getUser() != null ? payment.getUser().getEmail() : "N/A",
                planName,
                price,
                payment.getStatus() != null ? payment.getStatus() : "UNKNOWN",
                payment.getResponseCode() != null ? payment.getResponseCode() : "",
                payment.getPaymentDate() != null ? payment.getPaymentDate() : java.time.LocalDateTime.now()
        );
    }
}