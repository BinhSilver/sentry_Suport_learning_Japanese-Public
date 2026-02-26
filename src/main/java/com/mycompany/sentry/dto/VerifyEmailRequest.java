package com.mycompany.sentry.dto;

import com.mycompany.sentry.validation.ValidEmail;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class VerifyEmailRequest {
    @NotBlank(message = "Email không được để trống")
    @ValidEmail
    private String email;
}


