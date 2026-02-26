package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * DTO cho biểu đồ số lượng giao dịch theo thời gian và trạng thái
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentCountsDTO {
    private String period;
    private Long successful; // PAID, COMPLETED
    private Long failed;     // CANCELLED, FAILED, etc.
    private Long pending;    // PENDING
}

