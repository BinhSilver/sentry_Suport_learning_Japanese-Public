package com.mycompany.sentry.validation;

import com.mycompany.sentry.constant.AppConstants;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Validator cho email theo yêu cầu chi tiết
 */
public class EmailValidator implements ConstraintValidator<ValidEmail, String> {

    // Pattern để kiểm tra ký tự hợp lệ trong local part theo RFC 5322 (hỗ trợ Unicode chữ/số)
    private static final Pattern LOCAL_PART_VALID_CHARS =
            Pattern.compile("^[\\p{L}\\p{N}!#$%&'*+/=?^_`{|}~.-]+$", Pattern.UNICODE_CASE);
    
    // Pattern để kiểm tra quoted string trong local part: "email"
    private static final Pattern QUOTED_LOCAL_PART = Pattern.compile("^\"[^\"]+\"$");
    
    // Pattern để kiểm tra HTML tags
    private static final Pattern HTML_TAG_PATTERN = Pattern.compile("<[^>]+>");
    
    // Pattern để kiểm tra domain hợp lệ (cơ bản)
    private static final Pattern DOMAIN_PATTERN = Pattern.compile(
        "^[\\p{L}\\p{N}]([\\p{L}\\p{N}-]{0,61}[\\p{L}\\p{N}])?(\\.[\\p{L}\\p{N}]([\\p{L}\\p{N}-]{0,61}[\\p{L}\\p{N}])?)*\\.[\\p{L}]{2,}$",
        Pattern.UNICODE_CASE
    );
    
    // Pattern tối ưu để kiểm tra blacklist keywords trong local part
    // Sử dụng word boundary và compiled pattern để tăng hiệu suất
    private static final Pattern BLACKLIST_LOCAL_PART_PATTERN = createBlacklistPattern();
    
    // Set chứa các từ khóa blacklist để lookup nhanh O(1) - lưu dạng lowercase
    private static final Set<String> BLACKLIST_KEYWORDS_SET = new HashSet<>();
    static {
        for (String keyword : AppConstants.EMAIL_BLACKLIST_KEYWORDS) {
            BLACKLIST_KEYWORDS_SET.add(keyword.toLowerCase());
        }
    }
    
    // Set chứa các disposable email domains (email tạm thời)
    private static final Set<String> DISPOSABLE_EMAIL_DOMAINS = new HashSet<>(Arrays.asList(
        "10minutemail.com", "guerrillamail.com", "mailinator.com", "tempmail.com",
        "throwaway.email", "temp-mail.org", "getnada.com", "mohmal.com",
        "fakeinbox.com", "trashmail.com", "mintemail.com", "yopmail.com",
        "sharklasers.com", "spamgourmet.com", "maildrop.cc", "getairmail.com",
        "example.com", "example.org", "example.net", "test.com", "test.org"
    ));
    
    /**
     * Tạo regex pattern tối ưu để kiểm tra blacklist keywords
     * Pattern này sẽ match các từ khóa với word boundary và separators
     */
    private static Pattern createBlacklistPattern() {
        // Tạo pattern: \b(keyword1|keyword2|...)\b hoặc với separators
        StringBuilder patternBuilder = new StringBuilder();
        patternBuilder.append("(?:^|[\\.\\-_])(");
        
        for (int i = 0; i < AppConstants.EMAIL_BLACKLIST_KEYWORDS.length; i++) {
            if (i > 0) patternBuilder.append("|");
            // Escape special regex characters
            String keyword = Pattern.quote(AppConstants.EMAIL_BLACKLIST_KEYWORDS[i].toLowerCase());
            patternBuilder.append(keyword);
        }
        
        patternBuilder.append(")(?:[\\.\\-_]|\\d|$)");
        return Pattern.compile(patternBuilder.toString(), Pattern.CASE_INSENSITIVE);
    }

    @Override
    public void initialize(ValidEmail constraintAnnotation) {
        // Không cần khởi tạo gì
    }

    @Override
    public boolean isValid(String email, ConstraintValidatorContext context) {
        if (email == null) {
            return true; // @NotBlank sẽ xử lý null
        }

        String errorMessage = validateEmail(email);
        if (errorMessage != null) {
            setMessage(context, errorMessage);
            return false;
        }

        return true;
    }

    /**
     * Static method để validate email và trả về message lỗi (null nếu hợp lệ)
     * Hữu ích cho việc validate trong controller mà không cần context
     */
    public static String validateEmail(String email) {
        if (email == null) {
            return AppConstants.MSG_VALIDATION_EMAIL_EMPTY;
        }

        // Trim spaces đầu và cuối (theo yêu cầu valid case)
        String trimmedEmail = email.trim();
        
        // Kiểm tra email rỗng
        if (trimmedEmail.isEmpty()) {
            return AppConstants.MSG_VALIDATION_EMAIL_EMPTY;
        }

        // Kiểm tra độ dài tổng của email (sau khi trim)
        if (trimmedEmail.length() > AppConstants.MAX_EMAIL_TOTAL_LENGTH) {
            return AppConstants.MSG_EMAIL_TOO_LONG;
        }

        // Kiểm tra có chứa @ không
        int atIndex = trimmedEmail.indexOf('@');
        if (atIndex == -1) {
            return AppConstants.MSG_EMAIL_MISSING_AT;
        }

        // Kiểm tra chỉ có một @
        if (trimmedEmail.indexOf('@', atIndex + 1) != -1) {
            return AppConstants.MSG_EMAIL_MULTIPLE_AT;
        }

        // Kiểm tra comment sau email (TC56): email@domain.com (Joe Smith)
        // Tìm dấu ngoặc đơn mở sau @
        int openParenIndex = trimmedEmail.indexOf('(', atIndex);
        if (openParenIndex > atIndex && trimmedEmail.indexOf(')', openParenIndex) > openParenIndex) {
            return AppConstants.MSG_EMAIL_COMMENT_NOT_ALLOWED;
        }

        // Kiểm tra nhiều email trong một chuỗi
        // TC49: mail1, mail2 (có dấu phẩy)
        if (trimmedEmail.contains(",")) {
            return AppConstants.MSG_EMAIL_MULTIPLE_EMAILS;
        }
        
        // Kiểm tra khoảng trắng trong email (trừ khi là quoted string)
        // TC50: mail1 mail2, TC51: mail1.mail2, TC52: mail1-mail2
        // Nếu có space, có thể là nhiều email được nhập cùng lúc
        if (trimmedEmail.contains(" ")) {
            // Kiểm tra xem có phải quoted string không
            String beforeAt = trimmedEmail.substring(0, atIndex);
            if (beforeAt.startsWith("\"") && beforeAt.endsWith("\"")) {
                // Toàn bộ local part là quoted string, cho phép space trong ngoặc kép
                // Không reject
            } else {
                // Có space nhưng không phải quoted string -> nhiều email
                return AppConstants.MSG_EMAIL_MULTIPLE_EMAILS;
            }
        }

        // Tách local part và domain
        String localPart = trimmedEmail.substring(0, atIndex);
        String domain = trimmedEmail.substring(atIndex + 1);

        // Kiểm tra local part không rỗng
        if (localPart.isEmpty()) {
            return AppConstants.MSG_EMAIL_LOCAL_PART_EMPTY;
        }

        // Xử lý quoted string trong local part (TC10): "email"@domain.com
        boolean isQuoted = false;
        String unquotedLocalPart = localPart;
        if (QUOTED_LOCAL_PART.matcher(localPart).matches()) {
            isQuoted = true;
            unquotedLocalPart = localPart.substring(1, localPart.length() - 1); // Bỏ dấu ngoặc kép
            if (unquotedLocalPart.isEmpty()) {
                return AppConstants.MSG_EMAIL_LOCAL_PART_EMPTY;
            }
        }

        // Kiểm tra độ dài local part (sau khi bỏ dấu ngoặc kép nếu có)
        int localPartLength = unquotedLocalPart.length();
        if (localPartLength < AppConstants.MIN_EMAIL_LOCAL_PART_LENGTH) {
            return AppConstants.MSG_EMAIL_LOCAL_PART_TOO_SHORT;
        }
        if (localPartLength > AppConstants.MAX_EMAIL_LOCAL_PART_LENGTH) {
            return AppConstants.MSG_EMAIL_LOCAL_PART_TOO_LONG;
        }

        // Kiểm tra blacklist - tối ưu hóa bằng pattern matching và set lookup
        String localPartLower = unquotedLocalPart.toLowerCase();
        
        // 1. Kiểm tra nhanh bằng Set lookup O(1) - nếu local part chính xác bằng từ khóa
        if (BLACKLIST_KEYWORDS_SET.contains(localPartLower)) {
            return AppConstants.MSG_EMAIL_BLACKLISTED;
        }
        
        // 2. Kiểm tra nếu local part bắt đầu bằng từ khóa + số hoặc separator
        // (keyword trong set đã là lowercase)
        for (String keyword : BLACKLIST_KEYWORDS_SET) {
            if (localPartLower.startsWith(keyword)) {
                int keywordLength = keyword.length();
                if (localPartLower.length() > keywordLength) {
                    char nextChar = localPartLower.charAt(keywordLength);
                    // Chặn nếu ký tự tiếp theo là số hoặc separator
                    if (Character.isDigit(nextChar) || 
                        nextChar == '.' || nextChar == '_' || nextChar == '-') {
                        return AppConstants.MSG_EMAIL_BLACKLISTED;
                    }
                }
            }
        }
        
        // 3. Sử dụng compiled regex pattern để kiểm tra nhanh hơn
        // Pattern này sẽ match các từ khóa với separators hoặc ở đầu/cuối
        if (BLACKLIST_LOCAL_PART_PATTERN.matcher(localPartLower).find()) {
            return AppConstants.MSG_EMAIL_BLACKLISTED;
        }

        // Kiểm tra ký tự hợp lệ trong local part (chữ, số, _, ., -, +)
        // Nếu là quoted string, cho phép nhiều ký tự hơn trong ngoặc kép
        if (!isQuoted) {
            if (!LOCAL_PART_VALID_CHARS.matcher(unquotedLocalPart).matches()) {
                return AppConstants.MSG_EMAIL_INVALID_CHARACTERS;
            }
        } else {
            // Quoted string cho phép nhiều ký tự hơn, nhưng vẫn kiểm tra không có ký tự điều khiển
            boolean hasInvalidQuotedChar = unquotedLocalPart.chars().anyMatch(Character::isISOControl);
            if (hasInvalidQuotedChar) {
                return AppConstants.MSG_EMAIL_INVALID_CHARACTERS;
            }
        }

        // Kiểm tra không có ".." trong local part (chỉ cho unquoted)
        if (!isQuoted && unquotedLocalPart.contains("..")) {
            return AppConstants.MSG_EMAIL_DOUBLE_DOT;
        }

        // Kiểm tra không bắt đầu bằng "." (chỉ cho unquoted)
        if (!isQuoted && unquotedLocalPart.startsWith(".")) {
            return AppConstants.MSG_EMAIL_DOT_START;
        }

        // Kiểm tra không kết thúc bằng "." trước @ (chỉ cho unquoted)
        if (!isQuoted && unquotedLocalPart.endsWith(".")) {
            return AppConstants.MSG_EMAIL_DOT_END;
        }

        // Kiểm tra domain không rỗng
        if (domain.isEmpty()) {
            return AppConstants.MSG_EMAIL_DOMAIN_EMPTY;
        }

        // Kiểm tra không kết thúc bằng "@"
        if (trimmedEmail.endsWith("@")) {
            return AppConstants.MSG_EMAIL_AT_END;
        }

        // Kiểm tra không có "-" ngay trước hoặc sau "@"
        if (localPart.endsWith("-") || domain.startsWith("-")) {
            return AppConstants.MSG_EMAIL_DASH_AROUND_AT;
        }

        // Kiểm tra HTML tags
        if (HTML_TAG_PATTERN.matcher(trimmedEmail).find()) {
            return AppConstants.MSG_EMAIL_HTML_TAGS;
        }

        // Kiểm tra domain hợp lệ
        // Cho phép domain là IP address trong ngoặc vuông [123.123.123.123] (TC16)
        if (domain.startsWith("[") && domain.endsWith("]")) {
            String ipAddress = domain.substring(1, domain.length() - 1);
            if (!isValidIPAddress(ipAddress)) {
                return AppConstants.MSG_EMAIL_DOMAIN_IP_INVALID;
            }
        } else if (isValidIPAddress(domain)) {
            // Cho phép IP address không có ngoặc vuông (TC15): email@123.123.123.123
            // Đã hợp lệ, không cần kiểm tra thêm
        } else {
            // Kiểm tra domain thông thường
            // Kiểm tra domain không kết thúc bằng dấu chấm (TC41)
            if (domain.endsWith(".")) {
                return AppConstants.MSG_EMAIL_DOMAIN_ENDS_WITH_DOT;
            }
            
            // Kiểm tra domain không có ".." (TC43)
            if (domain.contains("..")) {
                return AppConstants.MSG_EMAIL_DOMAIN_DOUBLE_DOT;
            }
            
            // Kiểm tra domain thiếu TLD: email@domain (không có .com/.net/etc)
            int lastDotIndex = domain.lastIndexOf('.');
            if (lastDotIndex == -1) {
                return AppConstants.MSG_EMAIL_DOMAIN_MISSING_TLD;
            }
            
            // Kiểm tra TLD phải có ít nhất 2 ký tự (TC48)
            String tld = domain.substring(lastDotIndex + 1);
            if (tld.length() < 2) {
                return AppConstants.MSG_EMAIL_DOMAIN_TLD_TOO_SHORT;
            }
            
            // Kiểm tra domain pattern
            if (!DOMAIN_PATTERN.matcher(domain).matches()) {
                return AppConstants.MSG_EMAIL_DOMAIN_PATTERN_INVALID;
            }
            
            // Kiểm tra disposable email domains (email tạm thời) - O(1) lookup
            String domainLower = domain.toLowerCase();
            if (DISPOSABLE_EMAIL_DOMAINS.contains(domainLower)) {
                return AppConstants.MSG_EMAIL_BLACKLISTED;
            }
            
            // Kiểm tra blacklist trong domain - tối ưu hóa bằng Set lookup
            // Lấy phần domain chính (bỏ TLD) để kiểm tra
            String domainMain = lastDotIndex > 0 ? domainLower.substring(0, lastDotIndex) : domainLower;
            
            // Kiểm tra nhanh bằng Set lookup O(1) - nếu domain chính bằng từ khóa
            if (BLACKLIST_KEYWORDS_SET.contains(domainMain)) {
                return AppConstants.MSG_EMAIL_BLACKLISTED;
            }
            
            // Kiểm tra domain chứa từ khóa với separators - keyword trong set đã là lowercase
            for (String keyword : BLACKLIST_KEYWORDS_SET) {
                // Kiểm tra nếu domain bắt đầu bằng từ khóa + separator
                if (domainMain.startsWith(keyword + ".") || 
                    domainMain.startsWith(keyword + "-")) {
                    return AppConstants.MSG_EMAIL_BLACKLISTED;
                }
                // Kiểm tra nếu domain kết thúc bằng separator + từ khóa
                if (domainMain.endsWith("." + keyword) || 
                    domainMain.endsWith("-" + keyword)) {
                    return AppConstants.MSG_EMAIL_BLACKLISTED;
                }
                // Kiểm tra nếu domain chứa separator + từ khóa + separator
                if (domainMain.contains("." + keyword + ".") || 
                    domainMain.contains("-" + keyword + "-") ||
                    domainMain.contains("." + keyword + "-") ||
                    domainMain.contains("-" + keyword + ".")) {
                    return AppConstants.MSG_EMAIL_BLACKLISTED;
                }
            }
        }

        // Validate theo chuẩn RFC bằng Jakarta Mail để đảm bảo tính tương thích
        try {
            InternetAddress internetAddress = new InternetAddress(trimmedEmail, true);
            internetAddress.validate();
        } catch (AddressException ex) {
            return AppConstants.MSG_EMAIL_INVALID_FORMAT;
        }

        return null; // Email hợp lệ
    }

    /**
     * Kiểm tra địa chỉ IP hợp lệ (IPv4)
     */
    private static boolean isValidIPAddress(String ip) {
        if (ip == null || ip.isEmpty()) {
            return false;
        }
        String[] parts = ip.split("\\.");
        if (parts.length != 4) {
            return false;
        }
        try {
            for (String part : parts) {
                int num = Integer.parseInt(part);
                if (num < 0 || num > 255) {
                    return false;
                }
            }
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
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

