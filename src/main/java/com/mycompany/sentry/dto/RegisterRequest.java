package com.mycompany.sentry.dto;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.validation.PasswordPolicyUtil;
import com.mycompany.sentry.validation.ValidEmail;
import com.mycompany.sentry.validation.ValidFullName;
import com.mycompany.sentry.validation.ValidPassword;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class RegisterRequest {
    @NotBlank(message = "Email không được để trống")
    @ValidEmail
    private String email;

    @NotBlank(message = AppConstants.MSG_VALIDATION_PASSWORD_EMPTY)
    @ValidPassword
    private String password;

    @NotBlank(message = AppConstants.MSG_PASSWORD_CONFIRM_REQUIRED)
    private String confirmPassword;

    @NotBlank(message = "Họ tên không được để trống")
    @ValidFullName
    private String fullName;

    @Pattern(regexp = AppConstants.PHONE_REGEX, message = "Số điện thoại không hợp lệ")
    private String phoneNumber;
    
    private String japaneseLevel;
    
    @NotBlank(message = "Giới tính không được để trống")
    @Pattern(regexp = AppConstants.GENDER_REGEX, message = "Giới tính phải là Nam, Nữ hoặc Khác")
    private String gender;
    
    @NotNull(message = "RoleID không được để trống")
    @Min(value = AppConstants.MIN_ROLE_ID, message = "RoleID không hợp lệ")
    @Max(value = AppConstants.MAX_ROLE_ID, message = "RoleID không hợp lệ")
    private Integer roleID = AppConstants.ROLE_FREE_USER;

    @AssertTrue(message = AppConstants.MSG_PASSWORD_CONFIRM_NOT_MATCH)
    public boolean isPasswordConfirmed() {
        if (password == null || confirmPassword == null) {
            return true;
        }
        return password.equals(confirmPassword);
    }

    @AssertTrue(message = AppConstants.MSG_PASSWORD_CONTAINS_EMAIL)
    public boolean isPasswordNotContainingEmail() {
        if (password == null || email == null) {
            return true;
        }
        return !PasswordPolicyUtil.containsEmailToken(password, email);
    }
}

