package com.mycompany.sentry.validation;

import com.mycompany.sentry.constant.AppConstants;

import java.util.regex.Pattern;

/**
 * Helper class chứa logic validate password theo chính sách bảo mật.
 */
public final class PasswordPolicyUtil {

    private static final Pattern UPPERCASE_PATTERN = Pattern.compile("[A-Z]");
    private static final Pattern LOWERCASE_PATTERN = Pattern.compile("[a-z]");
    private static final Pattern DIGIT_PATTERN = Pattern.compile("\\d");
    private static final Pattern SPECIAL_CHAR_PATTERN = Pattern.compile("[^A-Za-z0-9\\s]");
    private static final Pattern WHITESPACE_PATTERN = Pattern.compile("\\s");

    private PasswordPolicyUtil() {
    }

    public static String validateCoreRules(String password) {
        if (password == null || password.isBlank()) {
            return AppConstants.MSG_VALIDATION_PASSWORD_EMPTY;
        }

        if (password.length() < AppConstants.MIN_PASSWORD_LENGTH) {
            return AppConstants.MSG_PASSWORD_TOO_SHORT;
        }

        if (password.length() > AppConstants.MAX_PASSWORD_LENGTH) {
            return AppConstants.MSG_PASSWORD_TOO_LONG;
        }

        if (!UPPERCASE_PATTERN.matcher(password).find()) {
            return AppConstants.MSG_PASSWORD_MISSING_UPPERCASE;
        }

        if (!LOWERCASE_PATTERN.matcher(password).find()) {
            return AppConstants.MSG_PASSWORD_MISSING_LOWERCASE;
        }

        if (!DIGIT_PATTERN.matcher(password).find()) {
            return AppConstants.MSG_PASSWORD_MISSING_DIGIT;
        }

        if (!SPECIAL_CHAR_PATTERN.matcher(password).find()) {
            return AppConstants.MSG_PASSWORD_MISSING_SPECIAL;
        }

        if (WHITESPACE_PATTERN.matcher(password).find()) {
            return AppConstants.MSG_PASSWORD_HAS_WHITESPACE;
        }

        if (password.chars().distinct().count() == 1) {
            return AppConstants.MSG_PASSWORD_ALL_CHARACTERS_SAME;
        }

        if (containsEmoji(password)) {
            return AppConstants.MSG_PASSWORD_CONTAINS_EMOJI;
        }

        return null;
    }

    public static boolean containsEmailToken(String password, String email) {
        if (password == null || email == null || email.isBlank()) {
            return false;
        }

        String normalizedPassword = password.toLowerCase();
        String normalizedEmail = email.trim().toLowerCase();

        if (normalizedPassword.contains(normalizedEmail)) {
            return true;
        }

        int atIndex = normalizedEmail.indexOf('@');
        if (atIndex > 0) {
            String localPart = normalizedEmail.substring(0, atIndex);
            return !localPart.isBlank() && normalizedPassword.contains(localPart);
        }

        return false;
    }

    public static int calculateStrengthScore(String password) {
        if (password == null || password.isBlank()) {
            return 0;
        }

        int score = 0;
        if (password.length() >= AppConstants.MIN_PASSWORD_LENGTH) score++;
        if (password.length() >= 12) score++;
        if (UPPERCASE_PATTERN.matcher(password).find()) score++;
        if (LOWERCASE_PATTERN.matcher(password).find()) score++;
        if (DIGIT_PATTERN.matcher(password).find()) score++;
        if (SPECIAL_CHAR_PATTERN.matcher(password).find()) score++;
        if (!WHITESPACE_PATTERN.matcher(password).find()) score++;

        return score;
    }

    private static boolean containsEmoji(String value) {
        return value.codePoints().anyMatch(cp ->
                Character.getType(cp) == Character.SURROGATE
                        || Character.getType(cp) == Character.OTHER_SYMBOL
                        || cp > 0xFFFF);
    }
}

