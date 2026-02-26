package com.mycompany.sentry.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentListItemDTO(
        Integer paymentID,
        Long orderCode,
        String userName,
        String userEmail,
        String planName,
        BigDecimal price,
        String status,
        String responseCode,
        LocalDateTime paymentDate
) {}

