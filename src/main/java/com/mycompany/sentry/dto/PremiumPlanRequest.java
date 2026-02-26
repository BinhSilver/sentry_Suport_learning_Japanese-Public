package com.mycompany.sentry.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PremiumPlanRequest {
    
    @NotBlank(message = "Tên gói không được để trống")
    @Size(max = 100, message = "Tên gói không được vượt quá 100 ký tự")
    private String planName;

    @NotNull(message = "Giá không được để trống")
    @DecimalMin(value = "1000.0", inclusive = true, message = "Giá phải ít nhất 1000 VNĐ")
    @Digits(integer = 10, fraction = 2, message = "Giá không hợp lệ")
    private BigDecimal price;

    @NotNull(message = "Thời hạn không được để trống")
    @Min(value = 1, message = "Thời hạn phải ít nhất 1 tháng")
    @Max(value = 120, message = "Thời hạn không được vượt quá 120 tháng")
    private Integer durationInMonths;

    @Size(max = 255, message = "Mô tả không được vượt quá 255 ký tự")
    private String description;
}

