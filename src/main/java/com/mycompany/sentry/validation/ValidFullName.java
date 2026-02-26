package com.mycompany.sentry.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.*;

/**
 * Custom annotation để validate Full Name theo yêu cầu:
 * - Chỉ cho phép: chữ cái (a-z, A-Z), Unicode (có dấu tiếng Việt), khoảng trắng
 * - Không cho phép: số, ký tự đặc biệt, HTML, SQL injection, emoji
 * - Min length: 2 ký tự
 * - Max length: 50 ký tự
 * - Tự động trim spaces đầu/cuối
 * - Không cho phép nhiều space liên tiếp
 */
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = FullNameValidator.class)
@Documented
public @interface ValidFullName {
    String message() default "Họ tên không hợp lệ";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}

