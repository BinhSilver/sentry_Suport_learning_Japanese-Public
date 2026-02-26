// ===== CONSTANTS =====
const CONFIG = {
    EMAIL_CHECK_DEBOUNCE_MS: 500,
    OTP_RESEND_COOLDOWN_SECONDS: 60,
    OTP_EXPIRE_SECONDS: 300,
    MESSAGE_AUTO_HIDE_MS: 8000,
    OTP_LENGTH: 6,
    MIN_PASSWORD_LENGTH: 8,
    MAX_PASSWORD_LENGTH: 32,
    MAX_EMAIL_LENGTH: 256,
    MAX_CERTIFICATE_FILE_SIZE: 10 * 1024 * 1024, // 10MB
    
    // Selectors
    SELECTORS: {
        VALIDATION_MSG_CLASS: 'validation-msg',
        REGISTER_FORM: 'registerForm',
        OTP_FORM: 'otpForm',
        // Forgot password selectors (optional, only used if present on page)
        FP_EMAIL_FORM: 'forgotEmailForm',
        FP_OTP_FORM: 'forgotOtpForm',
        FP_CHANGE_FORM: 'forgotChangeForm',
        FP_EMAIL: 'fpEmail',
        FP_OTP_CODE: 'fpOtpCode',
        FP_NEW_PASSWORD: 'fpNewPassword',
        FP_CONFIRM_PASSWORD: 'fpConfirmPassword',
        FP_EMAIL_DISPLAY: 'fpEmailDisplay',
        FP_VERIFY_BTN: 'fpVerifyBtn',
        FP_MESSAGE_ID: 'fpMessage',
        FP_OTP_MESSAGE_ID: 'fpOtpMessage',
        FP_CHANGE_MESSAGE_ID: 'fpChangeMessage',
        EMAIL: 'email',
        PASSWORD: 'password',
        CONFIRM_PASSWORD: 'confirmPassword',
        FULL_NAME: 'fullName',
        PHONE_NUMBER: 'phoneNumber',
        ROLE: 'role',
        CERTIFICATE: 'certificate',
        CERTIFICATE_BOX: 'certificateBox',
        OTP_CODE: 'otpCode',
        VERIFY_BTN: 'verifyBtn',
        RESEND_OTP_BTN: 'resendOtpBtn',
        COUNTDOWN_TIMER: 'countdownTimer',
        OTP_EMAIL_DISPLAY: 'otpEmailDisplay',
        CSRF_TOKEN: 'meta[name="_csrf"]',
        CSRF_HEADER: 'meta[name="_csrf_header"]',
        JAPANESE_LEVEL: 'japaneseLevel',
        GENDER: 'gender'
    },
    
    // Values
    VALUES: {
        ROLE_TEACHER: 'teacher',
        ROLE_STUDENT: 'student',
        GENDER_DEFAULT: 'Khác',
        ROLE_ID_TEACHER: 3,
        ROLE_ID_STUDENT: 1
    },
    
    // Messages
    MESSAGES: {
        EMAIL_INVALID: 'Email không hợp lệ',
        EMAIL_TOO_LONG: 'Email không được vượt quá 256 ký tự',
        EMAIL_WHITESPACE: 'Email không được chứa khoảng trắng',
        EMAIL_EMOJI: 'Email không được chứa emoji hoặc ký tự đặc biệt',
        EMAIL_REQUIRED: 'Email không được để trống',
        PASSWORD_REQUIRED: 'Mật khẩu không được để trống',
        PASSWORD_TOO_SHORT: 'Mật khẩu phải có ít nhất 8 ký tự',
        PASSWORD_TOO_LONG: 'Mật khẩu không được vượt quá 32 ký tự',
        PASSWORD_NEED_UPPER: 'Mật khẩu phải chứa ít nhất 1 chữ hoa',
        PASSWORD_NEED_LOWER: 'Mật khẩu phải chứa ít nhất 1 chữ thường',
        PASSWORD_NEED_DIGIT: 'Mật khẩu phải chứa ít nhất 1 chữ số',
        PASSWORD_NEED_SPECIAL: 'Mật khẩu phải chứa ít nhất 1 ký tự đặc biệt',
        PASSWORD_WHITESPACE: 'Mật khẩu không được chứa khoảng trắng',
        PASSWORD_REPEAT: 'Mật khẩu không được gồm toàn ký tự giống nhau',
        PASSWORD_EMOJI: 'Mật khẩu không được chứa emoji hoặc ký tự đặc biệt',
        PASSWORD_INJECTION: 'Mật khẩu không được chứa chuỗi HTML/SQL nguy hiểm',
        PASSWORD_CONTAINS_EMAIL: 'Mật khẩu không được chứa email hoặc username',
        PASSWORD_WEAK: 'Mật khẩu chưa đủ mạnh',
        PASSWORD_MEDIUM: 'Mật khẩu đạt mức an toàn',
        PASSWORD_STRONG: 'Mật khẩu mạnh',
        PASSWORD_MISMATCH: 'Mật khẩu xác nhận không khớp',
        PASSWORD_MATCH: 'Mật khẩu khớp',
        CONFIRM_PASSWORD_REQUIRED: 'Vui lòng nhập xác nhận mật khẩu',
        CONFIRM_PASSWORD_WHITESPACE: 'Xác nhận mật khẩu không được chứa khoảng trắng',
        FORGOT_EMAIL_REQUIRED: 'Vui lòng nhập email để nhận OTP',
        FORGOT_RATE_LIMIT: 'Bạn vừa yêu cầu OTP, vui lòng thử lại sau.',
        FORGOT_SERVER_ERROR: 'Không thể gửi OTP, vui lòng thử lại sau.',
        OTP_REQUIRED: 'Vui lòng nhập mã OTP gồm 6 chữ số',
        OTP_INVALID: 'Mã OTP không hợp lệ',
        OTP_EXPIRED: 'OTP đã hết hạn. Vui lòng gửi lại.',
        PASSWORD_UPDATE_SUCCESS: 'Đổi mật khẩu thành công. Vui lòng đăng nhập lại.',
        PHONE_INVALID: 'Số điện thoại không hợp lệ (VD: 0912345678)',
        PHONE_VALID: 'Số điện thoại hợp lệ',
        NAME_TOO_SHORT: 'Họ tên phải có ít nhất 2 ký tự',
        NAME_TOO_LONG: 'Họ tên không được quá 50 ký tự',
        NAME_NO_NUMBERS: 'Họ tên không được chứa số',
        NAME_NO_SPECIAL_CHARS: 'Họ tên không được chứa ký tự đặc biệt (@, !, #, $, %, v.v.)',
        NAME_NO_EMOJI: 'Họ tên không được chứa emoji hoặc ký tự đặc biệt',
        NAME_MULTIPLE_SPACES: 'Họ tên không được chứa nhiều khoảng trắng liên tiếp',
        NAME_ONLY_SPACES: 'Họ tên không được chỉ chứa khoảng trắng',
        NAME_HTML_TAGS: 'Họ tên không được chứa thẻ HTML',
        NAME_SQL_INJECTION: 'Họ tên chứa ký tự không hợp lệ hoặc có thể gây nguy hiểm',
        NAME_INVALID_CHARACTERS: 'Họ tên chỉ được chứa chữ cái (bao gồm tiếng Việt có dấu) và khoảng trắng',
        NAME_VALID: 'Họ tên hợp lệ',
        EMAIL_ALREADY_EXISTS: 'Email này đã được sử dụng',
        CONFIRM_PASSWORD_MISMATCH: 'Mật khẩu xác nhận không khớp!',
        ROLE_REQUIRED: 'Vui lòng chọn vai trò (Học sinh/Giáo viên)!',
        CERTIFICATE_REQUIRED: 'Vui lòng upload chứng chỉ giảng dạy!',
        FIELDS_REQUIRED: 'Vui lòng điền đầy đủ thông tin bắt buộc!',
        OTP_INVALID_LENGTH: 'Mã OTP phải có 6 số!',
        EMAIL_INVALID_OTP: 'Email không hợp lệ!',
        CSRF_TOKEN_MISSING: 'Lỗi bảo mật: Không tìm thấy CSRF token. Vui lòng tải lại trang.',
        SERVER_ERROR: 'Có lỗi xảy ra khi kết nối đến server. Vui lòng thử lại!',
        OTP_ERROR: 'Có lỗi xảy ra. Vui lòng thử lại!'
    },
    
    // Endpoints
    ENDPOINTS: {
        CHECK_EMAIL: '/api/validation/check-email',
        REGISTER: '/register/user',
        OTP_VERIFY: '/otp/verify',
        OTP_RESEND: '/otp/resend',
        // Forgot password endpoints
        FP_VERIFY_EMAIL: `/forgot-password/verify`,
        FP_VERIFY_OTP: `/forgot-password/verify-otp`,
        FP_CHANGE_PASSWORD: `/forgot-password/change-password`
    }
};

// ============ HELPER FUNCTIONS - GLOBAL SCOPE ============

// Helper function: Basic email format check (minimal - backend will do full validation)
// Chỉ kiểm tra cơ bản: có @ và không rỗng, validation đầy đủ sẽ do backend xử lý
function isValidEmail(email) {
    if (!email || email.trim().length === 0) return false;
    return email.includes('@') && email.indexOf('@') > 0 && email.indexOf('@') < email.length - 1;
}

function containsEmoji(value) {
    if (!value) return false;
    return /[\u{1F300}-\u{1FAFF}\u{1F600}-\u{1F64F}]/u.test(value);
}

function hasInjectionPayload(value) {
    if (!value) return false;
    const patterns = [/</, />/, /script/i, /select/i, /insert/i, /delete/i, /drop/i, /--/, /;/];
    return patterns.some((pattern) => pattern.test(value));
}

function evaluatePasswordPolicy(password, email = '') {
    const value = password || '';
    const trimmedEmail = (email || '').trim().toLowerCase();
    const normalizedPassword = value.toLowerCase();

    if (!value) {
        return { valid: false, level: 'weak', message: CONFIG.MESSAGES.PASSWORD_REQUIRED };
    }

    if (value.length < CONFIG.MIN_PASSWORD_LENGTH) {
        return { valid: false, level: 'weak', message: CONFIG.MESSAGES.PASSWORD_TOO_SHORT };
    }

    if (value.length > CONFIG.MAX_PASSWORD_LENGTH) {
        return { valid: false, level: 'weak', message: CONFIG.MESSAGES.PASSWORD_TOO_LONG };
    }

    if (!/[A-Z]/.test(value)) {
        return { valid: false, level: 'weak', message: CONFIG.MESSAGES.PASSWORD_NEED_UPPER };
    }

    if (!/[a-z]/.test(value)) {
        return { valid: false, level: 'weak', message: CONFIG.MESSAGES.PASSWORD_NEED_LOWER };
    }

    if (!/\d/.test(value)) {
        return { valid: false, level: 'weak', message: CONFIG.MESSAGES.PASSWORD_NEED_DIGIT };
    }

    if (!/[^A-Za-z0-9\s]/.test(value)) {
        return { valid: false, level: 'weak', message: CONFIG.MESSAGES.PASSWORD_NEED_SPECIAL };
    }

    if (/\s/.test(value)) {
        return { valid: false, level: 'weak', message: CONFIG.MESSAGES.PASSWORD_WHITESPACE };
    }

    if (/^([\W\w])\1+$/.test(value)) {
        return { valid: false, level: 'weak', message: CONFIG.MESSAGES.PASSWORD_REPEAT };
    }

    if (containsEmoji(value)) {
        return { valid: false, level: 'weak', message: CONFIG.MESSAGES.PASSWORD_EMOJI };
    }

    if (hasInjectionPayload(value)) {
        return { valid: false, level: 'weak', message: CONFIG.MESSAGES.PASSWORD_INJECTION };
    }

    if (trimmedEmail) {
        const localPart = trimmedEmail.split('@')[0];
        if (normalizedPassword.includes(trimmedEmail) ||
            (localPart && normalizedPassword.includes(localPart))) {
            return { valid: false, level: 'weak', message: CONFIG.MESSAGES.PASSWORD_CONTAINS_EMAIL };
        }
    }

    const score = [
        value.length >= 12,
        /[A-Z]/.test(value),
        /[a-z]/.test(value),
        /\d/.test(value),
        /[^A-Za-z0-9\s]/.test(value)
    ].filter(Boolean).length;

    let level = 'medium';
    if (score <= 2) level = 'weak';
    if (score >= 4) level = 'strong';

    const successMessage = level === 'strong'
        ? CONFIG.MESSAGES.PASSWORD_STRONG
        : CONFIG.MESSAGES.PASSWORD_MEDIUM;

    return { valid: true, level, message: successMessage };
}

function preventUnsafeClipboard(input) {
    if (!input) return;
    ['paste', 'drop'].forEach((eventName) => {
        input.addEventListener(eventName, (e) => {
            e.preventDefault();
        });
    });
}


function maskEmailForDisplay(email) {
    if (!email) return '';
    const value = email.trim();
    const atIndex = value.indexOf('@');
    if (atIndex <= 1) {
        return value ? `***${value.substring(Math.max(atIndex, 0))}` : '';
    }
    const local = value.substring(0, atIndex);
    const domain = value.substring(atIndex);
    const first = local.charAt(0);
    const last = local.charAt(local.length - 1);
    return `${first}***${last}${domain}`;
}

function validateForgotEmailValue(email) {
    if (!email || email.trim().length === 0) {
        return CONFIG.MESSAGES.FORGOT_EMAIL_REQUIRED;
    }
    const value = email.trim();
    if (value.length > CONFIG.MAX_EMAIL_LENGTH) {
        return CONFIG.MESSAGES.EMAIL_TOO_LONG;
    }
    if (/\s/.test(value)) {
        return CONFIG.MESSAGES.EMAIL_WHITESPACE;
    }
    if (containsEmoji(value)) {
        return CONFIG.MESSAGES.EMAIL_EMOJI;
    }
    const basicPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!basicPattern.test(value)) {
        return CONFIG.MESSAGES.EMAIL_INVALID;
    }
    return null;
}

function showForgotMessage(targetId, type, message) {
    const el = document.getElementById(targetId);
    if (!el) return;
    el.textContent = message || '';
    el.classList.remove('success', 'error', 'show');
    if (message) {
        if (type) el.classList.add(type);
        el.classList.add('show');
    }
}

function setButtonLoading(button, isLoading, loadingText) {
    if (!button) return;
    const label = button.querySelector('.btn-label') || button;
    const spinner = button.querySelector('.btn-spinner');
    if (!button.dataset.defaultText) {
        button.dataset.defaultText = label.textContent.trim();
    }
    if (isLoading) {
        label.textContent = loadingText || 'Đang xử lý...';
        button.classList.add('loading');
        button.disabled = true;
        if (spinner) spinner.style.display = 'inline-block';
    } else {
        label.textContent = button.dataset.defaultText;
        button.classList.remove('loading');
        button.disabled = false;
        if (spinner) spinner.style.display = '';
    }
}

// Helper function: Clear validation message
function clearValidationMessage(inputElement) {
    const existingMsg = inputElement.parentElement.querySelector(`.${CONFIG.SELECTORS.VALIDATION_MSG_CLASS}`);
    if (existingMsg) existingMsg.remove();
    inputElement.style.borderColor = '';
}

// Helper function: Show validation message under field
function showFieldValidation(inputElement, message, type) {
    // Remove existing message
    clearValidationMessage(inputElement);

    // Create new message
    const msgDiv = document.createElement('div');
    msgDiv.className = CONFIG.SELECTORS.VALIDATION_MSG_CLASS;
    msgDiv.textContent = message;
    msgDiv.style.fontSize = '12px';
    msgDiv.style.marginTop = '5px';
    msgDiv.style.marginLeft = '5px';
    msgDiv.setAttribute('role', 'alert');
    msgDiv.setAttribute('aria-live', 'polite');

    if (type === 'error') {
        msgDiv.style.color = '#dc3545';
        inputElement.style.borderColor = '#dc3545';
    } else if (type === 'success') {
        msgDiv.style.color = '#28a745';
        inputElement.style.borderColor = '#28a745';
    } else if (type === 'warning') {
        msgDiv.style.color = '#ffc107';
        inputElement.style.borderColor = '#ffc107';
    }

    inputElement.parentElement.appendChild(msgDiv);
}

// ===== UNIFIED MESSAGE DISPLAY FUNCTION =====
/**
 * Hiển thị message (thay thế showMessage và showOtpMessage)
 * @param message - nội dung message
 * @param type - 'success' hoặc 'error'
 * @param targetElementId - id của element để hiển thị (mặc định 'message')
 */
function displayMessage(message, type, targetElementId = 'message') {
    let target = document.getElementById(targetElementId);

    if (!target) {
        target = document.createElement('div');
        target.id = targetElementId;
        const formId = targetElementId === 'message' ? CONFIG.SELECTORS.REGISTER_FORM : CONFIG.SELECTORS.OTP_FORM;
        const form = document.getElementById(formId);
        if (form && form.parentElement) {
            form.parentElement.insertBefore(target, form);
        } else {
            document.body.prepend(target);
        }
    }

    target.textContent = message;
    target.style.display = 'block';
    target.style.padding = '10px';
    target.style.borderRadius = '8px';
    target.style.textAlign = 'center';
    target.style.fontSize = '14px';
    target.style.fontWeight = '500';
    target.style.marginTop = '10px';

    if (type === 'success') {
        target.style.backgroundColor = '#d4edda';
        target.style.color = '#155724';
        target.style.border = '1px solid #c3e6cb';
    } else if (type === 'error') {
        target.style.backgroundColor = '#f8d7da';
        target.style.color = '#721c24';
        target.style.border = '1px solid #f5c6cb';
    }

    // Tự động ẩn sau CONFIG.MESSAGE_AUTO_HIDE_MS ms
    setTimeout(() => {
        target.textContent = '';
        target.style.padding = '0';
    }, CONFIG.MESSAGE_AUTO_HIDE_MS);
}

// Helper function: Get CSRF token with error handling
function getCsrfToken() {
    const tokenEl = document.querySelector(CONFIG.SELECTORS.CSRF_TOKEN);
    const headerEl = document.querySelector(CONFIG.SELECTORS.CSRF_HEADER);

    if (!tokenEl || !headerEl) {
        return {
            token: null,
            header: null,
            error: true
        };
    }

    const token = tokenEl.getAttribute('content');
    const header = headerEl.getAttribute('content');

    if (!token || !header) {
        return {
            token: null,
            header: null,
            error: true
        };
    }

    return {
        token: token,
        header: header,
        error: false
    };
}

// ===== VALIDATION FUNCTIONS - GLOBAL SCOPE =====

// Validate password match
function validatePasswordMatch(passwordInput, confirmPasswordInput) {
    if (!passwordInput || !confirmPasswordInput) return;
    const password = passwordInput.value;
    const confirmPassword = confirmPasswordInput.value;

    if (confirmPassword.length === 0) {
        showFieldValidation(confirmPasswordInput, CONFIG.MESSAGES.CONFIRM_PASSWORD_REQUIRED, 'error');
        confirmPasswordInput.dataset.valid = 'false';
        return;
    }

    if (/\s/.test(confirmPassword)) {
        showFieldValidation(confirmPasswordInput, CONFIG.MESSAGES.CONFIRM_PASSWORD_WHITESPACE, 'error');
        confirmPasswordInput.dataset.valid = 'false';
        return;
    }

    if (password !== confirmPassword) {
        showFieldValidation(confirmPasswordInput, CONFIG.MESSAGES.PASSWORD_MISMATCH, 'error');
        confirmPasswordInput.dataset.valid = 'false';
    } else {
        showFieldValidation(confirmPasswordInput, CONFIG.MESSAGES.PASSWORD_MATCH, 'success');
        confirmPasswordInput.dataset.valid = 'true';
    }
}

// ===== OTP COUNTDOWN MODULE =====
const OtpCountdown = {
    interval: null,
    start() {
        let countdown = CONFIG.OTP_RESEND_COOLDOWN_SECONDS;
        const resendOtpBtn = document.getElementById(CONFIG.SELECTORS.RESEND_OTP_BTN);
        const countdownTimer = document.getElementById(CONFIG.SELECTORS.COUNTDOWN_TIMER);
        if (resendOtpBtn) resendOtpBtn.disabled = true;
        if (this.interval) clearInterval(this.interval);

        this.interval = setInterval(() => {
            if (countdownTimer) {
                countdownTimer.textContent = `⏰ Vui lòng đợi ${countdown} giây trước khi gửi lại mã OTP.`;
            }

            countdown--;

            if (countdown < 0) {
                clearInterval(this.interval);
                this.interval = null;
                if (resendOtpBtn) {
                    resendOtpBtn.disabled = false;
                    resendOtpBtn.style.background = 'transparent';
                }
                if (countdownTimer) {
                    countdownTimer.textContent = 'Bạn có thể gửi lại mã OTP.';
                    countdownTimer.style.color = 'green';
                }
            }
        }, 1000);
    }
};

// Export for external use
window.startOtpCountdown = () => OtpCountdown.start();

// ===== SINGLE DOMContentLoaded - ALL INITIALIZATION =====
document.addEventListener("DOMContentLoaded", function () {
    // Clean URL from password parameters
    if (window.location.search && /password=|confirmPassword=/.test(window.location.search)) {
        try {
            window.history.replaceState({}, document.title, window.location.pathname);
        } catch (_) {}
    }

    // ===== 1. ANIMATION HANDLERS =====
    const container = document.querySelector('.container');
    const registerBtn = document.querySelector('.register-btn');
    const loginBtn = document.querySelector('.login-btn');

    if (registerBtn) {
        registerBtn.addEventListener('click', (e) => {
            e.preventDefault();
            if (container) container.classList.add('active');
        });
    }

    if (loginBtn) {
        loginBtn.addEventListener('click', (e) => {
            e.preventDefault();
            window.location.href = '/login';
        });
    }

    // ===== 2. CERTIFICATE HANDLER =====
    const roleSelect = document.getElementById(CONFIG.SELECTORS.ROLE);
    const certificateBox = document.getElementById(CONFIG.SELECTORS.CERTIFICATE_BOX);
    const certificateInput = document.getElementById(CONFIG.SELECTORS.CERTIFICATE);

    if (roleSelect && certificateBox) {
        roleSelect.addEventListener("change", function () {
            const isTeacher = this.value === CONFIG.VALUES.ROLE_TEACHER;
            certificateBox.style.display = isTeacher ? "block" : "none";
            if (certificateInput) {
                certificateInput.required = isTeacher;
                if (!isTeacher) {
                    certificateInput.value = "";
                    // Ẩn tên file khi chuyển từ teacher sang student
                    const fileNameDisplay = document.getElementById('certificateFileName');
                    const fileInputLabel = document.getElementById('fileInputLabel');
                    if (fileNameDisplay) {
                        fileNameDisplay.style.display = 'none';
                    }
                    if (fileInputLabel) {
                        fileInputLabel.style.display = 'flex';
                    }
                }
            }
        });
    }

    if (certificateInput) {
        certificateInput.addEventListener("change", function() {
            const file = this.files[0];
            const fileNameDisplay = document.getElementById('certificateFileName');
            const fileNameText = fileNameDisplay ? fileNameDisplay.querySelector('.file-name-text') : null;
            const fileInputLabel = document.getElementById('fileInputLabel');
            
            if (file) {
                // Kiểm tra kích thước file trước
                if (file.size > CONFIG.MAX_CERTIFICATE_FILE_SIZE) {
                    displayMessage(`File quá lớn! Kích thước tối đa là ${CONFIG.MAX_CERTIFICATE_FILE_SIZE / (1024 * 1024)}MB. File hiện tại: ${(file.size / (1024 * 1024)).toFixed(2)}MB`, 'error');
                    this.value = "";
                    // Ẩn tên file và hiển thị lại label
                    if (fileNameDisplay) {
                        fileNameDisplay.style.display = 'none';
                    }
                    if (fileInputLabel) {
                        fileInputLabel.style.display = 'flex';
                    }
                    return;
                }
                
                // Kiểm tra định dạng file
                if (!file.name.toLowerCase().endsWith('.pdf') && file.type !== 'application/pdf') {
                    displayMessage('Chỉ chấp nhận file PDF!', 'error');
                    this.value = "";
                    if (fileNameDisplay) {
                        fileNameDisplay.style.display = 'none';
                    }
                    if (fileInputLabel) {
                        fileInputLabel.style.display = 'flex';
                    }
                    return;
                }
                
                // File hợp lệ - hiển thị tên file và ẩn label
                if (fileNameDisplay && fileNameText) {
                    fileNameText.textContent = file.name;
                    fileNameText.style.color = '#1f2937';
                    fileNameDisplay.style.display = 'flex';
                }
                if (fileInputLabel) {
                    fileInputLabel.style.display = 'none';
                }
                
                console.log("File hợp lệ:", file.name, "Size:", (file.size / 1024).toFixed(2) + "KB");
            }
        });
    }

    // ===== 3. REALTIME VALIDATION =====
    const emailInput = document.getElementById(CONFIG.SELECTORS.EMAIL);
    const passwordInput = document.getElementById(CONFIG.SELECTORS.PASSWORD);
    const confirmPasswordInput = document.getElementById(CONFIG.SELECTORS.CONFIRM_PASSWORD);
    const phoneInput = document.getElementById(CONFIG.SELECTORS.PHONE_NUMBER);
    const fullNameInput = document.getElementById(CONFIG.SELECTORS.FULL_NAME);
    let emailCheckTimeout = null;

    [passwordInput, confirmPasswordInput].forEach((input) => {
        if (!input) return;
        preventUnsafeClipboard(input);
        input.addEventListener('blur', () => {
            const trimmed = input.value.trim();
            if (input.value !== trimmed) {
                input.value = trimmed;
            }
        });
    });

    // Email validation
    if (emailInput) {
        emailInput.addEventListener('input', function() {
            clearTimeout(emailCheckTimeout);
            const email = this.value.trim();
            if (email.length === 0) return;

            emailCheckTimeout = setTimeout(async () => {
                // Chỉ kiểm tra cơ bản, để backend xử lý validation đầy đủ
                if (!email || email.trim().length === 0) {
                    clearValidationMessage(emailInput);
                    return;
                }

                try {
                    const response = await fetch(`${CONFIG.ENDPOINTS.CHECK_EMAIL}?email=${encodeURIComponent(email)}`);
                    const result = await response.json();

                    // Kiểm tra response status để xác định validation error hay success
                    if (response.status === 400) {
                        // Email không hợp lệ về format (backend đã validate và reject)
                        showFieldValidation(emailInput, result.message || CONFIG.MESSAGES.EMAIL_INVALID, 'error');
                        emailInput.dataset.valid = 'false';
                    } else if (result.exists) {
                        // Email hợp lệ về format nhưng đã tồn tại trong database
                        showFieldValidation(emailInput, result.message, 'error');
                        emailInput.dataset.valid = 'false';
                    } else {
                        // Email hợp lệ về format và có thể sử dụng (chưa tồn tại)
                        showFieldValidation(emailInput, result.message, 'success');
                        emailInput.dataset.valid = 'true';
                    }
                } catch (error) {
                    console.error('Error checking email:', error);
                    showFieldValidation(emailInput, 'Lỗi khi kiểm tra email. Vui lòng thử lại.', 'error');
                    emailInput.dataset.valid = 'false';
                }
            }, CONFIG.EMAIL_CHECK_DEBOUNCE_MS);
        });
    }

    // Password validation
    if (passwordInput) {
        passwordInput.addEventListener('input', function() {
            const password = this.value;
            const emailValue = emailInput ? emailInput.value.trim() : '';
            const result = evaluatePasswordPolicy(password, emailValue);

            if (!password) {
                showFieldValidation(passwordInput, CONFIG.MESSAGES.PASSWORD_REQUIRED, 'error');
                passwordInput.dataset.valid = 'false';
            } else if (!result.valid) {
                showFieldValidation(passwordInput, result.message, 'error');
                passwordInput.dataset.valid = 'false';
            } else {
                const messageType = result.level === 'strong' ? 'success' : 'warning';
                showFieldValidation(passwordInput, result.message, messageType);
                passwordInput.dataset.valid = 'true';
            }

            if (confirmPasswordInput && confirmPasswordInput.value) {
                validatePasswordMatch(passwordInput, confirmPasswordInput);
            }
        });
    }

    // Confirm password validation
    if (confirmPasswordInput) {
        confirmPasswordInput.addEventListener('input', () => {
            validatePasswordMatch(passwordInput, confirmPasswordInput);
        });
    }

    // Phone validation
    if (phoneInput) {
        phoneInput.addEventListener('input', function() {
            const phone = this.value.trim();
            if (phone.length === 0) return;

            if (!/^(\+84|0)[0-9]{8,9}$/.test(phone)) {
                showFieldValidation(phoneInput, CONFIG.MESSAGES.PHONE_INVALID, 'error');
                phoneInput.dataset.valid = 'false';
            } else {
                showFieldValidation(phoneInput, CONFIG.MESSAGES.PHONE_VALID, 'success');
                phoneInput.dataset.valid = 'true';
            }
        });
    }

    // Full name validation
    if (fullNameInput) {
        // Giới hạn max length để ngăn nhập thêm (TC10)
        fullNameInput.addEventListener('input', function() {
            const maxLength = 50;
            if (this.value.length > maxLength) {
                this.value = this.value.substring(0, maxLength);
            }
        });

        fullNameInput.addEventListener('input', function() {
            const name = this.value.trim();
            if (name.length === 0) {
                clearValidationMessage(fullNameInput);
                return;
            }

            // Kiểm tra độ dài
            if (name.length < 2) {
                showFieldValidation(fullNameInput, CONFIG.MESSAGES.NAME_TOO_SHORT, 'error');
                fullNameInput.dataset.valid = 'false';
                return;
            }
            
            if (name.length > 50) {
                showFieldValidation(fullNameInput, CONFIG.MESSAGES.NAME_TOO_LONG, 'error');
                fullNameInput.dataset.valid = 'false';
                return;
            }

            // Kiểm tra chỉ chứa space (N15)
            if (/^\s+$/.test(name)) {
                showFieldValidation(fullNameInput, CONFIG.MESSAGES.NAME_ONLY_SPACES, 'error');
                fullNameInput.dataset.valid = 'false';
                return;
            }

            // Kiểm tra nhiều space liên tiếp (N14)
            if (/\s{2,}/.test(name)) {
                showFieldValidation(fullNameInput, CONFIG.MESSAGES.NAME_MULTIPLE_SPACES, 'error');
                fullNameInput.dataset.valid = 'false';
                return;
            }

            // Kiểm tra số (N02, N03)
            if (/\d/.test(name)) {
                showFieldValidation(fullNameInput, CONFIG.MESSAGES.NAME_NO_NUMBERS, 'error');
                fullNameInput.dataset.valid = 'false';
                return;
            }

            // Kiểm tra HTML tags (N07)
            if (/<[^>]+>/.test(name)) {
                showFieldValidation(fullNameInput, CONFIG.MESSAGES.NAME_HTML_TAGS, 'error');
                fullNameInput.dataset.valid = 'false';
                return;
            }

            // Kiểm tra SQL injection patterns (N08)
            const sqlPattern = /(union|select|insert|update|delete|drop|exec|script|--|;|'|"|\/\*|\*\/|\s+or\s+|\s+and\s+|1=1|1='1)/i;
            if (sqlPattern.test(name)) {
                showFieldValidation(fullNameInput, CONFIG.MESSAGES.NAME_SQL_INJECTION, 'error');
                fullNameInput.dataset.valid = 'false';
                return;
            }

            // Kiểm tra ký tự đặc biệt (N04, N05, N06)
            const specialChars = /[@!#$%^&*()_+=\[\]{}|;:'",.<>?/~`]/;
            if (specialChars.test(name)) {
                showFieldValidation(fullNameInput, CONFIG.MESSAGES.NAME_NO_SPECIAL_CHARS, 'error');
                fullNameInput.dataset.valid = 'false';
                return;
            }

            // Kiểm tra emoji và ký tự không hợp lệ (N09)
            // Chỉ cho phép chữ cái Unicode và khoảng trắng
            const validPattern = /^[\p{L}\s]+$/u;
            if (!validPattern.test(name)) {
                showFieldValidation(fullNameInput, CONFIG.MESSAGES.NAME_NO_EMOJI, 'error');
                fullNameInput.dataset.valid = 'false';
                return;
            }

            // Hợp lệ
            showFieldValidation(fullNameInput, CONFIG.MESSAGES.NAME_VALID, 'success');
            fullNameInput.dataset.valid = 'true';
        });

        // Auto-trim khi blur (N12, N13)
        fullNameInput.addEventListener('blur', function() {
            this.value = this.value.trim();
        });
    }

    // ===== 4. REGISTRATION FORM HANDLER =====
    const registerForm = document.getElementById(CONFIG.SELECTORS.REGISTER_FORM) ||
                        document.querySelector('form[action="/signup"], form[action="/register/user"]');

    if (registerForm) {
        if (!registerForm.getAttribute('method') || registerForm.getAttribute('method').toLowerCase() !== 'post') {
            registerForm.setAttribute('method', 'post');
        }
        if (registerForm.getAttribute('action') !== CONFIG.ENDPOINTS.REGISTER) {
            registerForm.setAttribute('action', CONFIG.ENDPOINTS.REGISTER);
        }

        registerForm.addEventListener('submit', async function(e) {
            e.preventDefault();

            const password = passwordInput ? passwordInput.value : '';
            const confirmPassword = confirmPasswordInput ? confirmPasswordInput.value : '';
            const role = document.getElementById(CONFIG.SELECTORS.ROLE).value;
            const certificateInput = document.getElementById(CONFIG.SELECTORS.CERTIFICATE);
            const emailValue = emailInput ? emailInput.value.trim() : '';

            if (!password) {
                displayMessage(CONFIG.MESSAGES.PASSWORD_REQUIRED, 'error');
                passwordInput?.focus();
                return;
            }

            const passwordCheck = evaluatePasswordPolicy(password, emailValue);
            if (!passwordCheck.valid) {
                displayMessage(passwordCheck.message, 'error');
                passwordInput?.focus();
                return;
            }

            if (!confirmPassword) {
                displayMessage(CONFIG.MESSAGES.CONFIRM_PASSWORD_REQUIRED, 'error');
                confirmPasswordInput?.focus();
                return;
            }

            if (/\s/.test(confirmPassword)) {
                displayMessage(CONFIG.MESSAGES.CONFIRM_PASSWORD_WHITESPACE, 'error');
                confirmPasswordInput?.focus();
                return;
            }

            if (password !== confirmPassword) {
                displayMessage(CONFIG.MESSAGES.CONFIRM_PASSWORD_MISMATCH, 'error');
                confirmPasswordInput?.focus();
                return;
            }

            if (!role) {
                displayMessage(CONFIG.MESSAGES.ROLE_REQUIRED, 'error');
                return;
            }

            if (role === CONFIG.VALUES.ROLE_TEACHER && (!certificateInput.files || certificateInput.files.length === 0)) {
                displayMessage(CONFIG.MESSAGES.CERTIFICATE_REQUIRED, 'error');
                return;
            }

            // Check validation status của các field
            if (emailInput && emailInput.dataset.valid !== 'true') {
                displayMessage(CONFIG.MESSAGES.EMAIL_INVALID + '!', 'error');
                emailInput.focus();
                return;
            }

            if (passwordInput && passwordInput.dataset.valid !== 'true') {
                displayMessage(CONFIG.MESSAGES.PASSWORD_WEAK + '!', 'error');
                passwordInput.focus();
                return;
            }

            if (confirmPasswordInput && confirmPasswordInput.dataset.valid !== 'true') {
                displayMessage(CONFIG.MESSAGES.CONFIRM_PASSWORD_MISMATCH + '!', 'error');
                confirmPasswordInput.focus();
                return;
            }

            if (fullNameInput && fullNameInput.dataset.valid !== 'true') {
                displayMessage(CONFIG.MESSAGES.NAME_VALID + ' là bắt buộc!', 'error');
                fullNameInput.focus();
                return;
            }

            if (phoneInput && phoneInput.value.trim().length > 0 && phoneInput.dataset.valid !== 'true') {
                displayMessage(CONFIG.MESSAGES.PHONE_INVALID + '!', 'error');
                phoneInput.focus();
                return;
            }

            const genderValue = document.getElementById(CONFIG.SELECTORS.GENDER).value.trim();
            
            // Tạo FormData thay vì JSON để gửi file
            const formData = new FormData();
            formData.append('email', emailValue);
            formData.append('password', password);
            formData.append('confirmPassword', confirmPassword);
            formData.append('fullName', document.getElementById(CONFIG.SELECTORS.FULL_NAME).value.trim());
            const phoneNumber = document.getElementById(CONFIG.SELECTORS.PHONE_NUMBER).value.trim();
            if (phoneNumber) formData.append('phoneNumber', phoneNumber);
            const japaneseLevel = document.getElementById(CONFIG.SELECTORS.JAPANESE_LEVEL).value;
            if (japaneseLevel) formData.append('japaneseLevel', japaneseLevel);
            formData.append('gender', genderValue);
            formData.append('roleID', role === CONFIG.VALUES.ROLE_TEACHER ? CONFIG.VALUES.ROLE_ID_TEACHER : CONFIG.VALUES.ROLE_ID_STUDENT);
            
            // Thêm certificate file nếu có
            if (certificateInput && certificateInput.files && certificateInput.files.length > 0) {
                formData.append('certificate', certificateInput.files[0]);
            }

            if (!emailValue || !password || !confirmPassword || !document.getElementById(CONFIG.SELECTORS.FULL_NAME).value.trim() || !genderValue) {
                displayMessage(CONFIG.MESSAGES.FIELDS_REQUIRED, 'error');
                return;
            }

            if (!isValidEmail(emailValue)) {
                displayMessage(CONFIG.MESSAGES.EMAIL_INVALID + '!', 'error');
                return;
            }

            const submitBtn = registerForm.querySelector('button[type="submit"]');
            submitBtn.disabled = true;
            submitBtn.textContent = 'Đang đăng ký...';

            try {
                const csrf = getCsrfToken();
                if (csrf.error) {
                    displayMessage(CONFIG.MESSAGES.CSRF_TOKEN_MISSING, 'error');
                    submitBtn.disabled = false;
                    submitBtn.textContent = 'Đăng ký';
                    return;
                }

                const response = await fetch(CONFIG.ENDPOINTS.REGISTER, {
                    method: 'POST',
                    headers: {
                        'X-Requested-With': 'XMLHttpRequest',
                        [csrf.header]: csrf.token
                        // ⭐ KHÔNG set Content-Type để browser tự set với boundary cho multipart/form-data
                    },
                    body: formData
                });

                let result = {};
                try {
                    result = await response.json();
                } catch (_) {}

                if (response.ok && result.success) {
                    registerForm.style.display = 'none';
                    const otpForm = document.getElementById(CONFIG.SELECTORS.OTP_FORM);
                    if (otpForm) {
                        otpForm.style.display = 'block';
                        const otpEmailDisplay = document.getElementById(CONFIG.SELECTORS.OTP_EMAIL_DISPLAY);
                        if (otpEmailDisplay) {
                            otpEmailDisplay.textContent = emailValue;
                        }

                        sessionStorage.setItem('pendingEmail', emailValue);
                        displayMessage(result.message || 'Vui lòng kiểm tra email để lấy mã OTP.', 'success', 'otpMessage');
                        OtpCountdown.start();
                    }
                } else {
                    let errorMessage = result.message || 'Đăng ký thất bại!';

                    if (response.status === 409) {
                        errorMessage = CONFIG.MESSAGES.EMAIL_ALREADY_EXISTS + '. Vui lòng chọn email khác.';
                        const emailInput = document.getElementById(CONFIG.SELECTORS.EMAIL);
                        if (emailInput) {
                            emailInput.style.borderColor = '#dc3545';
                            emailInput.focus();
                            showFieldValidation(emailInput, CONFIG.MESSAGES.EMAIL_ALREADY_EXISTS, 'error');
                            emailInput.dataset.valid = 'false';
                        }
                    } else if (response.status === 400) {
                        errorMessage = 'Dữ liệu không hợp lệ. Vui lòng kiểm tra lại.';
                    } else if (response.status === 500) {
                        errorMessage = CONFIG.MESSAGES.SERVER_ERROR;
                    }

                    displayMessage(errorMessage, 'error');
                    submitBtn.disabled = false;
                    submitBtn.textContent = 'Đăng ký';
                    window.scrollTo({ top: 0, behavior: 'smooth' });
                }
            } catch (error) {
                console.error('Error:', error);
                displayMessage(CONFIG.MESSAGES.SERVER_ERROR, 'error');
                submitBtn.disabled = false;
                submitBtn.textContent = 'Đăng ký';
            }
        });
    }

    // ===== 5. OTP VERIFICATION HANDLER =====
    const otpForm = document.getElementById(CONFIG.SELECTORS.OTP_FORM);
    const otpCodeInput = document.getElementById(CONFIG.SELECTORS.OTP_CODE);
    const verifyBtn = document.getElementById(CONFIG.SELECTORS.VERIFY_BTN);
    const resendOtpBtn = document.getElementById(CONFIG.SELECTORS.RESEND_OTP_BTN);

    if (otpForm && verifyBtn) {
        otpForm.addEventListener('submit', async function(e) {
            e.preventDefault();

            const email = sessionStorage.getItem('pendingEmail');
            const otpCode = otpCodeInput.value.trim();

            if (!email) {
                displayMessage(CONFIG.MESSAGES.EMAIL_INVALID_OTP, 'error', 'otpMessage');
                return;
            }

            if (otpCode.length !== CONFIG.OTP_LENGTH) {
                displayMessage(CONFIG.MESSAGES.OTP_INVALID_LENGTH, 'error', 'otpMessage');
                return;
            }

            verifyBtn.disabled = true;
            verifyBtn.textContent = 'Đang xác thực...';

            try {
                const csrf = getCsrfToken();
                const headers = {
                    'Content-Type': 'application/x-www-form-urlencoded',
                    'X-Requested-With': 'XMLHttpRequest'
                };
                if (!csrf.error) {
                    headers[csrf.header] = csrf.token;
                }

                const response = await fetch(CONFIG.ENDPOINTS.OTP_VERIFY, {
                    method: 'POST',
                    headers: headers,
                    body: new URLSearchParams({ email: email, otp: otpCode })
                });

                const result = await response.json();

                if (result.success) {
                    displayMessage('Xác thực thành công! Tài khoản đã được kích hoạt.', 'success', 'otpMessage');
                    verifyBtn.style.display = 'none';
                    setTimeout(() => {
                        sessionStorage.removeItem('pendingEmail');
                        window.location.href = '/login';
                    }, 2000);
                } else {
                    displayMessage(result.message || 'Mã OTP không đúng!', 'error', 'otpMessage');
                    verifyBtn.disabled = false;
                    verifyBtn.textContent = 'Xác thực';
                    otpCodeInput.value = '';
                }
            } catch (error) {
                console.error('Error:', error);
                displayMessage(CONFIG.MESSAGES.OTP_ERROR, 'error', 'otpMessage');
                verifyBtn.disabled = false;
                verifyBtn.textContent = 'Xác thực';
            }
        });
    }

    if (resendOtpBtn) {
        resendOtpBtn.addEventListener('click', async function() {
            const email = sessionStorage.getItem('pendingEmail');

            if (!email) {
                displayMessage(CONFIG.MESSAGES.EMAIL_INVALID_OTP, 'error', 'otpMessage');
                return;
            }

            resendOtpBtn.disabled = true;
            resendOtpBtn.textContent = 'Đang gửi...';

            try {
                const csrf = getCsrfToken();
                const headers = {
                    'Content-Type': 'application/x-www-form-urlencoded',
                    'X-Requested-With': 'XMLHttpRequest'
                };
                if (!csrf.error) {
                    headers[csrf.header] = csrf.token;
                }

                const response = await fetch(CONFIG.ENDPOINTS.OTP_RESEND, {
                    method: 'POST',
                    headers: headers,
                    body: new URLSearchParams({ email: email })
                });

                const result = await response.json();

                if (response.ok && result.success) {
                    displayMessage('Đã gửi lại mã OTP. Vui lòng kiểm tra email.', 'success', 'otpMessage');
                    OtpCountdown.start();
                } else {
                    displayMessage(result.message || 'Gửi lại mã OTP thất bại!', 'error', 'otpMessage');
                    resendOtpBtn.disabled = false;
                    resendOtpBtn.textContent = 'Gửi lại mã OTP';
                }
            } catch (error) {
                console.error('Error:', error);
                displayMessage(CONFIG.MESSAGES.OTP_ERROR, 'error', 'otpMessage');
                resendOtpBtn.disabled = false;
                resendOtpBtn.textContent = 'Gửi lại mã OTP';
            }
        });
    }

    initForgotPasswordFlow();

    function initForgotPasswordFlow() {
        const emailForm = document.getElementById(CONFIG.SELECTORS.FP_EMAIL_FORM);
    if (!emailForm) return;

    const otpForm = document.getElementById(CONFIG.SELECTORS.FP_OTP_FORM);
    const resetForm = document.getElementById(CONFIG.SELECTORS.FP_CHANGE_FORM);
    if (!otpForm || !resetForm) return;
        const emailInput = document.getElementById(CONFIG.SELECTORS.FP_EMAIL);
        const otpInput = document.getElementById(CONFIG.SELECTORS.FP_OTP_CODE);
        const newPasswordInput = document.getElementById(CONFIG.SELECTORS.FP_NEW_PASSWORD);
        const confirmPasswordInput = document.getElementById(CONFIG.SELECTORS.FP_CONFIRM_PASSWORD);
        const emailDisplay = document.getElementById(CONFIG.SELECTORS.FP_EMAIL_DISPLAY);
        const sendBtn = document.getElementById('fpSendBtn');
        const verifyBtn = document.getElementById(CONFIG.SELECTORS.FP_VERIFY_BTN);
        const changeBtn = document.getElementById('fpChangeBtn');
        const steps = document.querySelectorAll('.fp-step');
        const forms = { email: emailForm, otp: otpForm, reset: resetForm };
        let cooldownTimer = null;

    const storedEmail = sessionStorage.getItem('fpEmail');
    const otpExpireAt = parseInt(sessionStorage.getItem('fpOtpExpireAt'), 10);

    if (storedEmail && emailInput) {
        emailInput.value = storedEmail;
    }
    if (storedEmail && emailDisplay) {
        emailDisplay.textContent = maskEmailForDisplay(storedEmail);
    }

    let storedStage = sessionStorage.getItem('fpStage');
    if (!storedEmail) {
        clearForgotSession();
        storedStage = 'email';
    }

    const now = Date.now();
    if (storedStage === 'otp' && (!otpExpireAt || otpExpireAt <= now)) {
        showForgotMessage(CONFIG.SELECTORS.FP_MESSAGE_ID, 'error', CONFIG.MESSAGES.OTP_EXPIRED);
        sessionStorage.removeItem('fpStage');
        sessionStorage.removeItem('fpOtp');
        sessionStorage.removeItem('fpOtpExpireAt');
        storedStage = 'email';
    }

    switchStage(forms[storedStage] ? storedStage : 'email');
    resumeCooldown();

        emailForm.addEventListener('submit', handleEmailSubmit);
        if (otpForm) {
            otpForm.addEventListener('submit', handleOtpSubmit);
        }
        if (resetForm) {
            resetForm.addEventListener('submit', handleResetSubmit);
        }

        if (emailInput) {
            emailInput.addEventListener('input', () => showForgotMessage(CONFIG.SELECTORS.FP_MESSAGE_ID));
        }

        [newPasswordInput, confirmPasswordInput].forEach((input) => {
            if (!input) return;
            preventUnsafeClipboard(input);
            input.addEventListener('blur', () => {
                input.value = input.value.trim();
            });
        });

        if (newPasswordInput) {
            newPasswordInput.addEventListener('input', () => {
                const password = newPasswordInput.value;
                const email = sessionStorage.getItem('fpEmail') || (emailInput ? emailInput.value.trim() : '');
                const result = evaluatePasswordPolicy(password, email);
                if (!password) {
                    clearValidationMessage(newPasswordInput);
                    return;
                }
                if (!result.valid) {
                    showFieldValidation(newPasswordInput, result.message, 'error');
                    newPasswordInput.dataset.valid = 'false';
                } else {
                    const type = result.level === 'strong' ? 'success' : 'warning';
                    showFieldValidation(newPasswordInput, result.message, type);
                    newPasswordInput.dataset.valid = 'true';
                }
                if (confirmPasswordInput && confirmPasswordInput.value) {
                    validatePasswordMatch(newPasswordInput, confirmPasswordInput);
                }
            });
        }

        if (confirmPasswordInput) {
            confirmPasswordInput.addEventListener('input', () => {
                validatePasswordMatch(newPasswordInput, confirmPasswordInput);
            });
        }

        function handleEmailSubmit(e) {
            e.preventDefault();
            const rawEmail = emailInput ? emailInput.value : '';
            const error = validateForgotEmailValue(rawEmail);
            if (error) {
                showForgotMessage(CONFIG.SELECTORS.FP_MESSAGE_ID, 'error', error);
                return;
            }
            const email = rawEmail.trim();
            showForgotMessage(CONFIG.SELECTORS.FP_MESSAGE_ID);
            setButtonLoading(sendBtn, true, 'Đang gửi...');
            const payload = { email };

            executeForgotRequest(CONFIG.ENDPOINTS.FP_VERIFY_EMAIL, payload)
                .then((result) => {
                    sessionStorage.setItem('fpEmail', email);
                    sessionStorage.setItem('fpStage', 'otp');
                    if (result.cooldownSeconds) {
                        sessionStorage.setItem('fpCooldownEnd', `${Date.now() + result.cooldownSeconds * 1000}`);
                    }
                    const expireSeconds = result.expiresIn || CONFIG.OTP_EXPIRE_SECONDS;
                    sessionStorage.setItem('fpOtpExpireAt', `${Date.now() + expireSeconds * 1000}`);
                    if (emailDisplay) {
                        emailDisplay.textContent = result.maskedEmail || maskEmailForDisplay(email);
                    }
                    showForgotMessage(CONFIG.SELECTORS.FP_MESSAGE_ID, 'success', result.message || 'Đã gửi OTP đến email.');
                    switchStage('otp');
                    startCooldown(result.cooldownSeconds || CONFIG.OTP_RESEND_COOLDOWN_SECONDS);
                })
                .catch(({ status, message }) => {
                    handleForgotError(status, message);
                    if (status === 429) {
                        startCooldown(CONFIG.OTP_RESEND_COOLDOWN_SECONDS);
                    }
                })
                .finally(() => setButtonLoading(sendBtn, false));
        }

        function handleOtpSubmit(e) {
            e.preventDefault();
            const email = sessionStorage.getItem('fpEmail');
            if (!email) {
                showForgotMessage(CONFIG.SELECTORS.FP_OTP_MESSAGE_ID, 'error', CONFIG.MESSAGES.EMAIL_INVALID_OTP);
                switchStage('email');
                return;
            }
            const otp = otpInput ? otpInput.value.trim() : '';
            if (!otp || !otp.match(new RegExp(`^\\d{${CONFIG.OTP_LENGTH}}$`))) {
                showForgotMessage(CONFIG.SELECTORS.FP_OTP_MESSAGE_ID, 'error', CONFIG.MESSAGES.OTP_REQUIRED);
                return;
            }
            showForgotMessage(CONFIG.SELECTORS.FP_OTP_MESSAGE_ID);
            setButtonLoading(verifyBtn, true, 'Đang xác minh...');

            executeForgotRequest(CONFIG.ENDPOINTS.FP_VERIFY_OTP, { email, otp })
                .then((result) => {
                    sessionStorage.setItem('fpStage', 'reset');
                    sessionStorage.setItem('fpOtp', otp);
                    sessionStorage.removeItem('fpOtpExpireAt');
                    showForgotMessage(CONFIG.SELECTORS.FP_OTP_MESSAGE_ID, 'success', result.message || 'OTP hợp lệ.');
                    switchStage('reset');
                })
                .catch(({ message }) => {
                    const errorMsg = message || CONFIG.MESSAGES.OTP_INVALID;
                    showForgotMessage(CONFIG.SELECTORS.FP_OTP_MESSAGE_ID, 'error', errorMsg);
                    if (message && message.toLowerCase().includes('hết hạn')) {
                        revertToEmailStage(errorMsg, { keepEmail: true });
                    }
                })
                .finally(() => setButtonLoading(verifyBtn, false));
        }

        function handleResetSubmit(e) {
            e.preventDefault();
            const email = sessionStorage.getItem('fpEmail');
            if (!email) {
                showForgotMessage(CONFIG.SELECTORS.FP_CHANGE_MESSAGE_ID, 'error', CONFIG.MESSAGES.EMAIL_INVALID_OTP);
                switchStage('email');
                return;
            }
            const newPassword = newPasswordInput ? newPasswordInput.value : '';
            const confirmPassword = confirmPasswordInput ? confirmPasswordInput.value : '';
            const validation = evaluatePasswordPolicy(newPassword, email);
            if (!newPassword) {
                showForgotMessage(CONFIG.SELECTORS.FP_CHANGE_MESSAGE_ID, 'error', CONFIG.MESSAGES.PASSWORD_REQUIRED);
                return;
            }
            if (!validation.valid) {
                showForgotMessage(CONFIG.SELECTORS.FP_CHANGE_MESSAGE_ID, 'error', validation.message);
                return;
            }
            if (!confirmPassword) {
                showForgotMessage(CONFIG.SELECTORS.FP_CHANGE_MESSAGE_ID, 'error', CONFIG.MESSAGES.CONFIRM_PASSWORD_REQUIRED);
                return;
            }
            if (/\s/.test(confirmPassword)) {
                showForgotMessage(CONFIG.SELECTORS.FP_CHANGE_MESSAGE_ID, 'error', CONFIG.MESSAGES.CONFIRM_PASSWORD_WHITESPACE);
                return;
            }
            if (newPassword !== confirmPassword) {
                showForgotMessage(CONFIG.SELECTORS.FP_CHANGE_MESSAGE_ID, 'error', CONFIG.MESSAGES.CONFIRM_PASSWORD_MISMATCH);
                return;
            }

            const otpValue = sessionStorage.getItem('fpOtp') || (otpInput ? otpInput.value.trim() : '');
            if (!otpValue) {
                showForgotMessage(CONFIG.SELECTORS.FP_CHANGE_MESSAGE_ID, 'error', CONFIG.MESSAGES.OTP_REQUIRED);
                switchStage('otp');
                return;
            }

            setButtonLoading(changeBtn, true, 'Đang đổi...');
            executeForgotRequest(CONFIG.ENDPOINTS.FP_CHANGE_PASSWORD, {
                email,
                newPassword,
                confirmPassword,
                otp: otpValue
            })
                .then((result) => {
                    showForgotMessage(CONFIG.SELECTORS.FP_CHANGE_MESSAGE_ID, 'success', result.message || CONFIG.MESSAGES.PASSWORD_UPDATE_SUCCESS);
                    clearForgotSession();
                    setTimeout(() => window.location.href = '/login', 1500);
                })
                .catch(({ message }) => {
                    showForgotMessage(CONFIG.SELECTORS.FP_CHANGE_MESSAGE_ID, 'error', message || CONFIG.MESSAGES.SERVER_ERROR);
                })
                .finally(() => setButtonLoading(changeBtn, false));
        }

        function clearForgotSession(options = {}) {
            if (!options.keepEmail) {
                sessionStorage.removeItem('fpEmail');
            }
            sessionStorage.removeItem('fpStage');
            sessionStorage.removeItem('fpOtp');
            sessionStorage.removeItem('fpCooldownEnd');
            sessionStorage.removeItem('fpOtpExpireAt');
        }

        function revertToEmailStage(message, options = {}) {
            clearForgotSession({ keepEmail: options.keepEmail });
            switchStage('email');
            if (message) {
                showForgotMessage(CONFIG.SELECTORS.FP_MESSAGE_ID, 'error', message);
            }
        }

        function handleForgotError(status, message) {
            const fallback = message || CONFIG.MESSAGES.FORGOT_SERVER_ERROR;
            showForgotMessage(CONFIG.SELECTORS.FP_MESSAGE_ID, 'error', fallback);
            if (status === 429) {
                showForgotMessage('fpCooldown', 'error', message || CONFIG.MESSAGES.FORGOT_RATE_LIMIT);
            }
        }

        function switchStage(stage) {
            Object.entries(forms).forEach(([key, form]) => {
                if (!form) return;
                form.style.display = key === stage ? 'block' : 'none';
            });
            steps.forEach((step) => {
                if (!step) return;
                step.classList.toggle('active', step.dataset.step === stage);
            });
            if (stage === 'email') {
                showForgotMessage(CONFIG.SELECTORS.FP_OTP_MESSAGE_ID);
                showForgotMessage(CONFIG.SELECTORS.FP_CHANGE_MESSAGE_ID);
            } else if (stage === 'otp') {
                showForgotMessage(CONFIG.SELECTORS.FP_CHANGE_MESSAGE_ID);
            }
            sessionStorage.setItem('fpStage', stage);
        }

        function startCooldown(seconds = CONFIG.OTP_RESEND_COOLDOWN_SECONDS) {
            if (!sendBtn) return;
            if (cooldownTimer) clearInterval(cooldownTimer);
            const target = Date.now() + seconds * 1000;
            sessionStorage.setItem('fpCooldownEnd', `${target}`);
            sendBtn.disabled = true;
            const update = () => {
                const remaining = Math.max(0, Math.ceil((target - Date.now()) / 1000));
                if (remaining > 0) {
                    showForgotMessage('fpCooldown', 'success', `Bạn có thể gửi lại sau ${remaining}s`);
                } else {
                    clearInterval(cooldownTimer);
                    cooldownTimer = null;
                    sessionStorage.removeItem('fpCooldownEnd');
                    showForgotMessage('fpCooldown');
                    sendBtn.disabled = false;
                }
            };
            update();
            cooldownTimer = setInterval(update, 1000);
        }

        function resumeCooldown() {
            const endTime = parseInt(sessionStorage.getItem('fpCooldownEnd'), 10);
            if (endTime && endTime > Date.now()) {
                startCooldown(Math.ceil((endTime - Date.now()) / 1000));
            } else if (sendBtn) {
                sendBtn.disabled = false;
                sessionStorage.removeItem('fpCooldownEnd');
            }
        }

        async function executeForgotRequest(url, payload) {
            const csrf = getCsrfToken();
            const headers = { 'Content-Type': 'application/json', 'X-Requested-With': 'XMLHttpRequest' };
            if (!csrf.error) {
                headers[csrf.header] = csrf.token;
            }
            const response = await fetch(url, {
                method: 'POST',
                headers,
                body: JSON.stringify(payload)
            });
            let result = {};
            try {
                result = await response.json();
            } catch (_) {}
            if (response.ok && result.success) {
                return result;
            }
            throw { status: response.status, message: result.message };
        }
    }
});


