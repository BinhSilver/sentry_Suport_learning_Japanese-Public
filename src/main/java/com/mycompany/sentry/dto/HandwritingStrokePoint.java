package com.mycompany.sentry.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Điểm dữ liệu của một nét vẽ trên canvas.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HandwritingStrokePoint {

    @NotNull
    private Double x;

    @NotNull
    private Double y;

    private Long t;
}

