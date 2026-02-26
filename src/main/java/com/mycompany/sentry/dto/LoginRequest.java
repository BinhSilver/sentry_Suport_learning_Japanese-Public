package com.mycompany.sentry.dto;

import lombok.Data;

/**
 * DTO cho request đăng nhập
 */
@Data
public class LoginRequest {
    private String email;
    private String password;
    private String deviceID; // Optional: ID của thiết bị
}

