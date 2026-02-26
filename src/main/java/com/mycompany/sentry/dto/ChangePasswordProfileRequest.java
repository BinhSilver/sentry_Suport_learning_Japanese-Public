package com.mycompany.sentry.dto;

import com.mycompany.sentry.constant.AppConstants;
import com.mycompany.sentry.validation.PasswordPolicyUtil;
import com.mycompany.sentry.validation.ValidPassword;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChangePasswordProfileRequest {
    @NotBlank(message = AppConstants.MSG_VALIDATION_PASSWORD_EMPTY)
    private String oldPassword;

    @NotBlank(message = AppConstants.MSG_VALIDATION_PASSWORD_EMPTY)
    @ValidPassword
    private String newPassword;

    @NotBlank(message = AppConstants.MSG_PASSWORD_CONFIRM_REQUIRED)
    private String confirmPassword;

    // Email sẽ được set từ controller để validate
    private String email;

    @AssertTrue(message = AppConstants.MSG_PASSWORD_CONFIRM_NOT_MATCH)
    public boolean isNewPasswordConfirmed() {
        if (newPassword == null || confirmPassword == null) {
            return true;
        }
        return newPassword.equals(confirmPassword);
    }

    @AssertTrue(message = AppConstants.MSG_PASSWORD_CONTAINS_EMAIL)
    public boolean isPasswordNotContainingEmail() {
        if (newPassword == null || email == null || email.isBlank()) {
            return true;
        }
        return !PasswordPolicyUtil.containsEmailToken(newPassword, email);
    }
}

