package com.mycompany.sentry.dto;

import java.math.BigDecimal;

/**
 * Tổng hợp thống kê cho trang Sale / Admin Dashboard.
 */
public record SummaryStatsDTO(
        long totalUsers,
        BigDecimal totalRevenue,
        int premiumThisMonth,
        long successfulPayments,
        long failedPayments,
        long pendingPayments
) {}