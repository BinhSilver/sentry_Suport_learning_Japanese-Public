package com.mycompany.sentry.dto;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.validation.PasswordPolicyUtil;
import com.mycompany.sentry.validation.ValidEmail;
import com.mycompany.sentry.validation.ValidPassword;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChangePasswordRequest {
    @NotBlank(message = AppConstants.MSG_VALIDATION_EMAIL_EMPTY)
    @ValidEmail
    private String email;

    @NotBlank(message = AppConstants.MSG_VALIDATION_PASSWORD_EMPTY)
    @ValidPassword
    private String newPassword;

    @NotBlank(message = AppConstants.MSG_PASSWORD_CONFIRM_REQUIRED)
    private String confirmPassword;

    @NotBlank(message = AppConstants.MSG_FP_OTP_INVALID)
    private String otp; // tùy chọn: gửi kèm để an toàn hơn khi đổi mật khẩu

    @AssertTrue(message = AppConstants.MSG_PASSWORD_CONFIRM_NOT_MATCH)
    public boolean isNewPasswordConfirmed() {
        if (newPassword == null || confirmPassword == null) {
            return true;
        }
        return newPassword.equals(confirmPassword);
    }

    @AssertTrue(message = AppConstants.MSG_PASSWORD_CONTAINS_EMAIL)
    public boolean isPasswordNotContainingEmail() {
        if (newPassword == null || email == null) {
            return true;
        }
        return !PasswordPolicyUtil.containsEmailToken(newPassword, email);
    }
}


