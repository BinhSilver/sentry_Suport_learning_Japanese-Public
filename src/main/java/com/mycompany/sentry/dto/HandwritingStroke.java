package com.mycompany.sentry.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Một nét vẽ bao gồm danh sách các điểm.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HandwritingStroke {

    @NotEmpty
    @Valid
    private List<HandwritingStrokePoint> points;
}

