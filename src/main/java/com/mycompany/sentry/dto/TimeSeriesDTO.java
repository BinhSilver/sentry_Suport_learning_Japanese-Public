package com.mycompany.sentry.dto;

import java.math.BigDecimal;

public record TimeSeriesDTO(
        String period,
        Long count,
        BigDecimal growth
) {

    // Constructor chính xác cho countUsersByMonth/Year
    public TimeSeriesDTO(String period, Long count) {
        this(period, count, null);
    }

    // Constructor chính xác cho sumRevenueByMonth/Year
    public TimeSeriesDTO(String period, BigDecimal growth) {
        this(period, 0L, growth);
    }

    // Constructor cho trường hợp đặc biệt - chỉ period
    public TimeSeriesDTO(String period) {
        this(period, 0L, null);
    }
}