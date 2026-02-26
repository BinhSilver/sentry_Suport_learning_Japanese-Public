package com.mycompany.sentry.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

/**
 * Custom annotation để validate email theo yêu cầu:
 * - Local part: 4-64 ký tự
 * - Email tổng: tối đa 256 ký tự
 * - Chỉ cho phép: chữ, số, _, ., - trong local part
 * - Không cho phép: SQL injection, HTML, Unicode, các ký tự đặc biệt
 */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = EmailValidator.class)
@Documented
public @interface ValidEmail {
    String message() default "Email không hợp lệ";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

