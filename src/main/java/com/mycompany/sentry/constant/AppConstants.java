package com.mycompany.sentry.constant;

/**
 * Hằng số toàn cục cho ứng dụng
 */
public class AppConstants {

    // ===== OTP CONSTANTS =====
    public static final int OTP_LENGTH = 6;
    public static final int OTP_EXPIRY_MINUTES = 5;

    // ===== VALIDATION CONSTANTS =====
    public static final int MIN_PASSWORD_LENGTH = 8;
    public static final int MAX_PASSWORD_LENGTH = 32;
    public static final int MIN_FULLNAME_LENGTH = 2;
    public static final int MAX_FULLNAME_LENGTH = 50; // Theo test case TC09
    public static final int MAX_EMAIL_LENGTH = 100; // Deprecated - sử dụng MAX_EMAIL_TOTAL_LENGTH
    // Email validation constants
    public static final int MIN_EMAIL_LOCAL_PART_LENGTH = 4;
    public static final int MAX_EMAIL_LOCAL_PART_LENGTH = 64;
    public static final int MAX_EMAIL_TOTAL_LENGTH = 256;
    
    // Email blacklist - các từ khóa không được phép trong local part (example/test emails)
    public static final String[] EMAIL_BLACKLIST_KEYWORDS = {
        "email", "example", "test", "sample", "demo", "trial",
        "admin", "administrator", "root", "user", "username",
        "temp", "temporary", "fake", "dummy", "placeholder",
        "noreply", "no-reply", "donotreply", "do-not-reply",
        "mail", "mailbox", "contact", "info", "support",
        "webmaster", "postmaster", "hostmaster", "abuse",
        "null", "undefined", "invalid", "error", "unknown"
    };
    public static final String PHONE_REGEX = "^(\\+84|0)[0-9]{8,9}$";
    public static final String PASSWORD_REGEX = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z\\d\\s])\\S{8,32}$";
    public static final String FULLNAME_REGEX = "^[^0-9]*$";
    public static final String GENDER_REGEX = "^(Nam|Nữ|Khác)$";

    // Password strength thresholds
    public static final int PASSWORD_STRENGTH_WEAK_THRESHOLD = 2;
    public static final int PASSWORD_STRENGTH_MEDIUM_THRESHOLD = 4;

    // Password strength levels
    public static final String PASSWORD_STRENGTH_NONE = "none";
    public static final String PASSWORD_STRENGTH_WEAK = "weak";
    public static final String PASSWORD_STRENGTH_MEDIUM = "medium";
    public static final String PASSWORD_STRENGTH_STRONG = "strong";

    // ===== FILE UPLOAD CONSTANTS =====
    public static final long MAX_CERTIFICATE_FILE_SIZE = 10 * 1024 * 1024; // 10MB
    public static final String ALLOWED_CERTIFICATE_EXTENSION = ".pdf";
    public static final long MAX_EXCEL_FILE_SIZE = 50 * 1024 * 1024; // 50MB

    // ===== ROLE CONSTANTS =====
    public static final Integer ROLE_FREE_USER = 1;
    public static final Integer ROLE_PREMIUM_USER = 2;
    public static final Integer ROLE_TEACHER = 3;
    public static final Integer ROLE_ADMIN = 4;
    public static final long MIN_ROLE_ID = 1L;
    public static final long MAX_ROLE_ID = 4L;

    // ===== UI CONSTANTS =====
    public static final String DEFAULT_GENDER = "Khác";

    // ===== ERROR MESSAGES =====
    public static final String MSG_REGISTRATION_SUCCESS = "Đăng ký thành công. Vui lòng kiểm tra email để lấy mã OTP.";
    public static final String MSG_REGISTRATION_ERROR = "Đã xảy ra lỗi khi đăng ký";
    public static final String MSG_OTP_SEND_FAILED = "Không thể gửi email OTP cho ";
    public static final String MSG_LESSON_NOT_FOUND = "Không tìm thấy bài học với ID: %d";
    public static final String MSG_QUIZ_NOT_FOUND = "Không tìm thấy bài kiểm tra với ID: %d";
    public static final String MSG_QUESTION_NOT_FOUND = "Không tìm thấy câu hỏi với ID: %d";

    // ===== VALIDATION MESSAGES =====
    public static final String MSG_VALIDATION_EMAIL_EMPTY = "Email không được để trống.";
    public static final String MSG_VALIDATION_EMAIL_EXISTS = "Email đã được sử dụng.";
    public static final String MSG_VALIDATION_EMAIL_AVAILABLE = "Email có thể sử dụng.";
    public static final String MSG_VALIDATION_EMAIL_CHECK_ERROR = "Lỗi khi kiểm tra email.";
    
    // Alias cho backward compatibility - sử dụng MSG_VALIDATION_EMAIL_EXISTS thay thế
    @Deprecated
    public static final String MSG_EMAIL_ALREADY_EXISTS = MSG_VALIDATION_EMAIL_EXISTS;
    // Email validation error messages
    public static final String MSG_EMAIL_INVALID_FORMAT = "Email không đúng định dạng.";
    public static final String MSG_EMAIL_LOCAL_PART_TOO_SHORT = "Phần trước @ phải có ít nhất 4 ký tự.";
    public static final String MSG_EMAIL_LOCAL_PART_TOO_LONG = "Phần trước @ không được vượt quá 64 ký tự.";
    public static final String MSG_EMAIL_TOO_LONG = "Email không được vượt quá 256 ký tự.";
    public static final String MSG_EMAIL_MISSING_AT = "Email phải chứa ký tự @.";
    public static final String MSG_EMAIL_MULTIPLE_AT = "Email chỉ được chứa một ký tự @.";
    public static final String MSG_EMAIL_INVALID_CHARACTERS = "Email chỉ được chứa chữ cái, số, dấu gạch dưới (_), dấu chấm (.), dấu gạch ngang (-) và dấu cộng (+).";
    public static final String MSG_EMAIL_DOUBLE_DOT = "Email không được chứa hai dấu chấm liên tiếp (..).";
    public static final String MSG_EMAIL_DOT_START = "Email không được bắt đầu bằng dấu chấm (.).";
    public static final String MSG_EMAIL_DOT_END = "Email không được kết thúc bằng dấu chấm (.) trước @.";
    public static final String MSG_EMAIL_AT_END = "Email không được kết thúc bằng ký tự @.";
    public static final String MSG_EMAIL_DASH_AROUND_AT = "Email không được có dấu gạch ngang (-) ngay trước hoặc sau @.";
    
    // Domain validation error messages - cụ thể cho từng trường hợp
    public static final String MSG_EMAIL_DOMAIN_EMPTY = "Phần sau @ (tên miền) không được để trống.";
    public static final String MSG_EMAIL_DOMAIN_ENDS_WITH_DOT = "Tên miền không được kết thúc bằng dấu chấm (.).";
    public static final String MSG_EMAIL_DOMAIN_DOUBLE_DOT = "Tên miền không được chứa hai dấu chấm liên tiếp (..).";
    public static final String MSG_EMAIL_DOMAIN_MISSING_TLD = "Tên miền phải có phần mở rộng (ví dụ: .com, .net, .org).";
    public static final String MSG_EMAIL_DOMAIN_TLD_TOO_SHORT = "Phần mở rộng tên miền (TLD) phải có ít nhất 2 ký tự (ví dụ: .com, .net).";
    public static final String MSG_EMAIL_DOMAIN_TLD_INVALID = "Phần mở rộng tên miền (TLD) không hợp lệ. Vui lòng sử dụng TLD hợp lệ như .com, .net, .org, .edu, .gov, v.v.";
    public static final String MSG_EMAIL_DOMAIN_IP_INVALID = "Địa chỉ IP trong email không hợp lệ. Mỗi phần của IP phải từ 0 đến 255.";
    public static final String MSG_EMAIL_DOMAIN_PATTERN_INVALID = "Tên miền không đúng định dạng. Vui lòng kiểm tra lại phần sau @.";
    
    // Security validation error messages
    public static final String MSG_EMAIL_SQL_INJECTION = "Email chứa ký tự không hợp lệ hoặc có thể gây nguy hiểm. Vui lòng không sử dụng các ký tự đặc biệt như SQL commands.";
    public static final String MSG_EMAIL_HTML_TAGS = "Email không được chứa thẻ HTML. Vui lòng chỉ nhập địa chỉ email thuần túy.";
    public static final String MSG_EMAIL_UNICODE = "Email không được chứa ký tự đặc biệt hoặc emoji. Chỉ sử dụng chữ cái, số và các ký tự tiếng Anh.";
    
    // Other validation error messages
    public static final String MSG_EMAIL_BLACKLISTED = "Email không được sử dụng từ khóa example/test. Vui lòng sử dụng email cá nhân hoặc email công ty của bạn.";
    public static final String MSG_EMAIL_MULTIPLE_EMAILS = "Vui lòng chỉ nhập một địa chỉ email. Không được nhập nhiều email cùng lúc (ví dụ: mail1, mail2).";
    public static final String MSG_EMAIL_COMMENT_NOT_ALLOWED = "Email không được chứa comment hoặc văn bản sau địa chỉ email (ví dụ: email@domain.com (Joe Smith)).";
    public static final String MSG_EMAIL_LOCAL_PART_EMPTY = "Phần trước @ không được để trống.";
    
    // ===== FULL NAME VALIDATION MESSAGES =====
    public static final String MSG_FULLNAME_EMPTY = "Họ tên không được để trống.";
    public static final String MSG_FULLNAME_TOO_SHORT = "Họ tên phải có ít nhất 2 ký tự.";
    public static final String MSG_FULLNAME_TOO_LONG = "Họ tên không được vượt quá 50 ký tự.";
    public static final String MSG_FULLNAME_NO_NUMBERS = "Họ tên không được chứa số.";
    public static final String MSG_FULLNAME_NO_SPECIAL_CHARS = "Họ tên không được chứa ký tự đặc biệt (@, !, #, $, %, v.v.).";
    public static final String MSG_FULLNAME_NO_EMOJI = "Họ tên không được chứa emoji hoặc ký tự đặc biệt.";
    public static final String MSG_FULLNAME_INVALID_CHARACTERS = "Họ tên chỉ được chứa chữ cái (bao gồm tiếng Việt có dấu) và khoảng trắng.";
    public static final String MSG_FULLNAME_MULTIPLE_SPACES = "Họ tên không được chứa nhiều khoảng trắng liên tiếp. Vui lòng chỉ sử dụng một khoảng trắng giữa các từ.";
    public static final String MSG_FULLNAME_ONLY_SPACES = "Họ tên không được chỉ chứa khoảng trắng.";
    public static final String MSG_FULLNAME_SQL_INJECTION = "Họ tên chứa ký tự không hợp lệ hoặc có thể gây nguy hiểm. Vui lòng không sử dụng các ký tự đặc biệt như SQL commands.";
    public static final String MSG_FULLNAME_HTML_TAGS = "Họ tên không được chứa thẻ HTML. Vui lòng chỉ nhập tên thuần túy.";

    public static final String MSG_VALIDATION_PASSWORD_EMPTY = "Mật khẩu không được để trống.";
    public static final String MSG_VALIDATION_PASSWORD_WEAK = "Mật khẩu yếu. Nên thêm chữ hoa, chữ thường, số và ký tự đặc biệt.";
    public static final String MSG_VALIDATION_PASSWORD_MEDIUM = "Mật khẩu trung bình. Có thể cải thiện bằng cách thêm ký tự đặc biệt.";
    public static final String MSG_VALIDATION_PASSWORD_STRONG = "Mật khẩu mạnh.";
    public static final String MSG_PASSWORD_TOO_SHORT = "Mật khẩu phải có ít nhất 8 ký tự.";
    public static final String MSG_PASSWORD_TOO_LONG = "Mật khẩu không được vượt quá 32 ký tự.";
    public static final String MSG_PASSWORD_MISSING_UPPERCASE = "Mật khẩu phải chứa ít nhất 1 chữ hoa.";
    public static final String MSG_PASSWORD_MISSING_LOWERCASE = "Mật khẩu phải chứa ít nhất 1 chữ thường.";
    public static final String MSG_PASSWORD_MISSING_DIGIT = "Mật khẩu phải chứa ít nhất 1 chữ số.";
    public static final String MSG_PASSWORD_MISSING_SPECIAL = "Mật khẩu phải chứa ít nhất 1 ký tự đặc biệt.";
    public static final String MSG_PASSWORD_HAS_WHITESPACE = "Mật khẩu không được chứa khoảng trắng hoặc ký tự xuống dòng.";
    public static final String MSG_PASSWORD_ALL_CHARACTERS_SAME = "Mật khẩu không được chứa toàn bộ ký tự giống nhau.";
    public static final String MSG_PASSWORD_CONTAINS_EMAIL = "Mật khẩu không được chứa email hoặc tên đăng nhập.";
    public static final String MSG_PASSWORD_CONTAINS_EMOJI = "Mật khẩu không được chứa emoji hoặc ký tự không hợp lệ.";
    public static final String MSG_PASSWORD_CONFIRM_REQUIRED = "Vui lòng nhập xác nhận mật khẩu.";
    public static final String MSG_PASSWORD_CONFIRM_NOT_MATCH = "Mật khẩu xác nhận không khớp.";

    // ===== OTP VERIFICATION MESSAGES =====
    public static final String MSG_OTP_VERIFY_SUCCESS = "Xác thực OTP thành công. Tài khoản đã được kích hoạt.";
    public static final String MSG_OTP_VERIFY_INVALID = "Mã OTP không đúng hoặc đã hết hạn.";
    public static final String MSG_OTP_VERIFY_USER_NOT_FOUND = "Không tìm thấy người dùng với email này.";
    public static final String MSG_OTP_VERIFY_ERROR = "Lỗi khi xác thực OTP: ";

    // ===== FORGOT PASSWORD MESSAGES =====
    public static final String MSG_FP_EMAIL_SENT = "Đã gửi mã OTP đến email để đặt lại mật khẩu.";
    public static final String MSG_FP_EMAIL_SENT_MASKED = "Đã gửi OTP đến %s. Vui lòng kiểm tra hộp thư.";
    public static final String MSG_FP_GENERIC_SENT = "Nếu email hợp lệ, OTP đã được gửi.";
    public static final String MSG_FP_EMAIL_REQUIRED = "Vui lòng nhập email.";
    public static final String MSG_FP_EMAIL_NOT_FOUND = "Email không tồn tại trong hệ thống.";
    public static final String MSG_FP_EMAIL_INVALID_FORMAT = "Email không hợp lệ.";
    public static final String MSG_FP_EMAIL_UNICODE_POLICY = "Email không được chứa ký tự đặc biệt không hợp lệ.";
    public static final String MSG_FP_ACCOUNT_INACTIVE = "Tài khoản chưa được kích hoạt.";
    public static final String MSG_FP_ACCOUNT_BANNED = "Tài khoản đã bị khóa, không thể gửi OTP.";
    public static final String MSG_FP_ACCOUNT_NOT_VERIFIED = "Vui lòng xác minh tài khoản trước khi đặt lại mật khẩu.";
    public static final String MSG_FP_OTP_VERIFIED = "OTP đã được xác minh.";
    public static final String MSG_FP_OTP_INVALID = "OTP không hợp lệ.";
    public static final String MSG_FP_OTP_EXPIRED = "OTP đã hết hạn.";
    public static final String MSG_FP_CHANGED = "Mật khẩu đã được thay đổi.";
    public static final String MSG_FP_CHANGE_FAILED = "Không thể thay đổi mật khẩu. Vui lòng thử lại.";
    public static final String MSG_FP_PASSWORD_SAME_AS_OLD = "Mật khẩu mới phải khác mật khẩu hiện tại.";
    public static final String MSG_FP_RATE_LIMIT = "Bạn đã yêu cầu gần đây. Vui lòng thử lại sau 60 giây.";
    public static final String MSG_FP_RATE_LIMIT_CUSTOM = "Bạn vừa yêu cầu OTP. Vui lòng thử lại sau %d giây.";
    public static final String MSG_FP_PASSWORD_MISMATCH = "Mật khẩu nhập lại không khớp.";
    public static final String MSG_FP_SERVER_ERROR = "Không thể gửi OTP, vui lòng thử lại sau.";

    // ===== OTP RESEND MESSAGES =====
    public static final String MSG_OTP_RESEND_EMAIL_NOT_FOUND = "Email không tồn tại hoặc chưa đăng ký.";
    public static final String MSG_OTP_RESEND_ALREADY_ACTIVE = "Tài khoản đã được kích hoạt.";
    public static final String MSG_OTP_RESEND_SUCCESS = "Mã OTP mới đã được gửi đến email của bạn.";
    public static final String MSG_OTP_RESEND_EMAIL_FAILED = "Không thể gửi lại mã OTP. Vui lòng thử lại sau.";

    // ===== CHANGE PASSWORD MESSAGES =====
    public static final String MSG_CHANGE_PASSWORD_OLD_REQUIRED = "Vui lòng nhập mật khẩu cũ.";
    public static final String MSG_CHANGE_PASSWORD_OLD_INCORRECT = "Mật khẩu cũ không đúng.";
    public static final String MSG_CHANGE_PASSWORD_SUCCESS = "Đổi mật khẩu thành công.";
    public static final String MSG_CHANGE_PASSWORD_FAILED = "Không thể đổi mật khẩu. Vui lòng thử lại.";
    public static final String MSG_CHANGE_PASSWORD_SAME_AS_OLD = "Mật khẩu mới phải khác mật khẩu cũ.";

    // ===== AUTHENTICATION MESSAGES =====
    public static final String MSG_AUTH_LOGIN_ERROR = "Đăng nhập thất bại. Vui lòng kiểm tra lại email và mật khẩu.";
    public static final String MSG_AUTH_LOGOUT_SUCCESS = "Đăng xuất thành công.";
    public static final String MSG_AUTH_SESSION_EXPIRED = "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.";
    public static final String MSG_AUTH_ACCESS_DENIED = "Bạn không có quyền truy cập trang này.";

    // ===== QUIZ MESSAGES =====
    public static final String MSG_QUIZ_CREATED = "Tạo quiz thành công";
    public static final String MSG_QUIZ_UPDATED = "Cập nhật quiz thành công";
    public static final String MSG_QUIZ_DELETED = "Xóa quiz thành công";
    public static final String MSG_QUIZ_SUBMITTED = "Nộp bài thành công";
    public static final String MSG_QUIZ_IMPORT_SUCCESS = "Import thành công %d quiz";
    public static final String MSG_QUESTION_MUST_HAVE_CORRECT_ANSWER = "Câu hỏi số %d ('%s') phải có ít nhất 1 đáp án đúng";
    public static final String MSG_CANNOT_VIEW_RESULT = "Bạn không có quyền xem kết quả này";

    // ===== EMAIL CONSTANTS =====
    public static final String EMAIL_FROM_ADDRESS = "de180346tranvanphuc@gmail.com";
    public static final String EMAIL_OTP_SUBJECT = "Mã OTP xác thực đăng ký - Sentry";
    public static final String EMAIL_OTP_GREETING = "Xin chào!";
    public static final String EMAIL_OTP_BODY_REGISTRATION = "Bạn đã đăng ký tài khoản trên Sentry.";
    public static final String EMAIL_OTP_BODY_CODE = "Mã OTP của bạn là: ";
    public static final String EMAIL_OTP_BODY_EXPIRY = "Mã OTP này sẽ hết hạn sau ";
    public static final String EMAIL_OTP_BODY_EXPIRY_UNIT = " phút.";
    public static final String EMAIL_OTP_BODY_WARNING = "Vui lòng không chia sẻ mã này với bất kỳ ai.";
    public static final String EMAIL_OTP_SIGNATURE = "Trân trọng,\nĐội ngũ Sentry";

    // Forgot password email content
    public static final String EMAIL_FP_SUBJECT = "Mã OTP quên mật khẩu - Sentry";
    public static final String EMAIL_FP_BODY_INTRO = "Bạn vừa yêu cầu đặt lại mật khẩu cho tài khoản Sentry.";

    // Ban user email content
    public static final String EMAIL_BAN_SUBJECT = "Thông báo tài khoản bị khóa - Sentry";
    public static final String EMAIL_BAN_BODY_INTRO = "Tài khoản của bạn trên nền tảng Sentry đã bị khóa do vi phạm quy định sử dụng.";
    public static final String EMAIL_BAN_BODY_APPEAL = "Nếu bạn có khiếu nại hoặc cần hỗ trợ, vui lòng liên hệ lại email này để được giải quyết.";
    public static final String EMAIL_BAN_SIGNATURE = "Trân trọng,\nĐội ngũ quản trị Sentry";
    
    // ===== TEACHER APPLICATION EMAIL CONSTANTS =====
    public static final String EMAIL_TEACHER_APPROVAL_SUBJECT = "Chúc mừng! Đơn đăng ký giáo viên của bạn đã được duyệt - Sentry";
    public static final String EMAIL_TEACHER_APPROVAL_GREETING = "Xin chào";
    public static final String EMAIL_TEACHER_APPROVAL_BODY_SUCCESS = "Chúc mừng! Đơn đăng ký làm giáo viên của bạn trên nền tảng Sentry đã được duyệt.";
    public static final String EMAIL_TEACHER_APPROVAL_BODY_FEATURES = "Bây giờ bạn có thể:\n- Tạo và quản lý khóa học\n- Tạo bài học và bài kiểm tra\n- Xem thống kê khóa học của mình\n- Truy cập vào trang quản lý giáo viên tại: /teacher/dashboard";
    public static final String EMAIL_TEACHER_APPROVAL_BODY_ACTION = "Hãy đăng nhập vào tài khoản của bạn để bắt đầu tạo khóa học đầu tiên!";
    
    public static final String EMAIL_TEACHER_REJECTION_SUBJECT = "Thông báo về đơn đăng ký giáo viên - Sentry";
    public static final String EMAIL_TEACHER_REJECTION_GREETING = "Xin chào";
    public static final String EMAIL_TEACHER_REJECTION_BODY_INTRO = "Rất tiếc, đơn đăng ký làm giáo viên của bạn trên nền tảng Sentry đã bị từ chối.";
    public static final String EMAIL_TEACHER_REJECTION_BODY_REASON = "Lý do từ chối:";
    public static final String EMAIL_TEACHER_REJECTION_BODY_ACTION = "Bạn có thể nộp lại đơn đăng ký sau khi đã khắc phục các vấn đề được nêu ra. Vui lòng truy cập: /profile/edit để nộp lại đơn.";
    public static final String EMAIL_TEACHER_REJECTION_BODY_CLOSING = "Nếu bạn có thắc mắc, vui lòng liên hệ với chúng tôi qua email này.";

    // ===== RATE LIMITING CONSTANTS =====
    public static final int RATE_LIMIT_MAX_REQUESTS = 100;
    public static final long RATE_LIMIT_TIME_WINDOW_MS = 60000; // 1 phút
    public static final int HTTP_STATUS_TOO_MANY_REQUESTS = 429;
    public static final String RATE_LIMIT_EXCEEDED_RESPONSE = "{\"error\":\"Too many requests. Please try again later.\"}";

    // ===== QUIZ CONSTANTS =====
    public static final int DEFAULT_QUESTION_TIME_LIMIT = 30; // 30 giây
    public static final int MAX_QUIZZES_PER_FILE = 50;
    public static final int MIN_QUESTIONS_PER_QUIZ = 1;
    public static final int MAX_QUESTION_TEXT_LENGTH = 1000;
    public static final int MIN_ANSWERS_PER_QUESTION = 2;

    // ===== MESSAGE CONSTANTS =====
    public static final int MIN_MESSAGE_CONTENT_LENGTH = 1;
    public static final int MAX_MESSAGE_CONTENT_LENGTH = 5000;

    // ===== SECURITY CONSTANTS =====
    public static final String SECURITY_HAS_TEACHER_OR_ADMIN = "hasRole('ROLE_TEACHER') or hasRole('ROLE_ADMIN')";
    public static final String ROLE_AUTH_TEACHER = "ROLE_TEACHER";
    public static final String ROLE_AUTH_ADMIN = "ROLE_ADMIN";
}
