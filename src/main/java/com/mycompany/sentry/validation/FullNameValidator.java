package com.mycompany.sentry.validation;

import com.mycompany.sentry.constant.AppConstants;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

/**
 * Validator cho Full Name theo yêu cầu chi tiết
 */
public class FullNameValidator implements ConstraintValidator<ValidFullName, String> {

    // Pattern để kiểm tra ký tự hợp lệ: chữ cái Unicode, khoảng trắng, dấu nháy, dấu gạch nối
    private static final Pattern VALID_CHARACTERS = Pattern.compile("^[\\p{L}\\s'\\-]+$", Pattern.UNICODE_CASE);
    
    // Pattern để kiểm tra HTML tags
    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]+>");
    
    // Pattern để kiểm tra emoji và ký tự đặc biệt không hợp lệ
    // Chỉ cho phép chữ cái Unicode, khoảng trắng, dấu nháy, dấu gạch nối
    private static final Pattern EMOJI_AND_SPECIAL_CHARS = Pattern.compile("[^\\p{L}\\s'\\-]");

    @Override
    public void initialize(ValidFullName constraintAnnotation) {
        // Không cần khởi tạo gì
    }

    @Override
    public boolean isValid(String fullName, ConstraintValidatorContext context) {
        if (fullName == null) {
            return true; // @NotBlank sẽ xử lý null
        }

        String errorMessage = validateFullName(fullName);
        if (errorMessage != null) {
            setMessage(context, errorMessage);
            return false;
        }

        return true;
    }

    /**
     * Static method để validate full name và trả về message lỗi (null nếu hợp lệ)
     */
    public static String validateFullName(String fullName) {
        if (fullName == null) {
            return AppConstants.MSG_FULLNAME_EMPTY;
        }

        // Kiểm tra chuỗi toàn khoảng trắng trước khi trim
        if (fullName.chars().allMatch(Character::isWhitespace)) {
            return AppConstants.MSG_FULLNAME_EMPTY;
        }

        // Trim spaces đầu và cuối
        String trimmedName = fullName.trim();
        
        // Kiểm tra name rỗng sau khi trim
        if (trimmedName.isEmpty()) {
            return AppConstants.MSG_FULLNAME_EMPTY;
        }

        // Kiểm tra độ dài
        if (trimmedName.length() < AppConstants.MIN_FULLNAME_LENGTH) {
            return AppConstants.MSG_FULLNAME_TOO_SHORT;
        }
        if (trimmedName.length() > AppConstants.MAX_FULLNAME_LENGTH) {
            return AppConstants.MSG_FULLNAME_TOO_LONG;
        }

        // Kiểm tra không được toàn là khoảng trắng (N15)
        if (trimmedName.matches("^\\s+$")) {
            return AppConstants.MSG_FULLNAME_ONLY_SPACES;
        }

        // Kiểm tra không có nhiều space liên tiếp (N14)
        if (trimmedName.contains("  ")) {
            return AppConstants.MSG_FULLNAME_MULTIPLE_SPACES;
        }

        // Kiểm tra ký tự hợp lệ: chỉ chữ cái (bao gồm Unicode) và khoảng trắng
        if (!VALID_CHARACTERS.matcher(trimmedName).matches()) {
            // Kiểm tra cụ thể xem có số không (N02, N03)
            if (Pattern.compile("\\d").matcher(trimmedName).find()) {
                return AppConstants.MSG_FULLNAME_NO_NUMBERS;
            }
            // Kiểm tra ký tự đặc biệt (N04, N05, N06)
            if (Pattern.compile("[@!#$%^&*()_+=\\[\\]{}|;:\".,<>?/~`]").matcher(trimmedName).find()) {
                return AppConstants.MSG_FULLNAME_NO_SPECIAL_CHARS;
            }
            // Kiểm tra emoji (N09)
            if (EMOJI_AND_SPECIAL_CHARS.matcher(trimmedName).find()) {
                return AppConstants.MSG_FULLNAME_NO_EMOJI;
            }
            return AppConstants.MSG_FULLNAME_INVALID_CHARACTERS;
        }

        // Kiểm tra HTML tags (N07)
        if (HTML_TAG_PATTERN.matcher(trimmedName).find()) {
            return AppConstants.MSG_FULLNAME_HTML_TAGS;
        }

        return null; // Full name hợp lệ
    }

    /**
     * Set custom error message
     */
    private void setMessage(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message)
                .addConstraintViolation();
    }
}

