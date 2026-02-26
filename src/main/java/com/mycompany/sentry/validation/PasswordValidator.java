package com.mycompany.sentry.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PasswordValidator implements ConstraintValidator<ValidPassword, String> {

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if (password == null) {
            return true; // @NotBlank sẽ xử lý null
        }

        String validationError = PasswordPolicyUtil.validateCoreRules(password);
        if (validationError != null) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(validationError)
                    .addConstraintViolation();
            return false;
        }

        return true;
    }
}

