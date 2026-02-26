package com.mycompany.sentry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PremiumPlanDTO {
    private Integer planID;
    private String planName;
    private BigDecimal price;
    private Integer durationInMonths;
    private String description;
}

