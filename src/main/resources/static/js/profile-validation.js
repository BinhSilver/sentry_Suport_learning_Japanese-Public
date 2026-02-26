// Profile form validation
document.addEventListener('DOMContentLoaded', function() {
    const form = document.querySelector('form[action*="/profile/update"]');
    if (!form) return;

    const fullNameInput = form.querySelector('input[name="fullName"]');
    const phoneInput = form.querySelector('input[name="phoneNumber"]');
    const avatarInput = form.querySelector('input[name="avatarFile"]');

    // Real-time validation for full name
    if (fullNameInput) {
        fullNameInput.addEventListener('blur', function() {
            validateFullName(this);
        });

        fullNameInput.addEventListener('input', function() {
            // Remove error styling while typing
            this.classList.remove('error');
            const errorMsg = this.parentElement.querySelector('.text-hint.error');
            if (errorMsg && !errorMsg.hasAttribute('th:if')) {
                errorMsg.remove();
            }
        });
    }

    // Real-time validation for phone number
    if (phoneInput) {
        // Only allow numbers
        phoneInput.addEventListener('keypress', function(e) {
            // Allow only numbers (0-9)
            if (e.key && !/[0-9]/.test(e.key)) {
                e.preventDefault();
            }
        });

        phoneInput.addEventListener('blur', function() {
            validatePhone(this);
        });

        phoneInput.addEventListener('input', function() {
            // Remove non-numeric characters
            this.value = this.value.replace(/[^0-9]/g, '');
            
            // Remove error styling while typing
            this.classList.remove('error');
            const errorMsg = this.parentElement.querySelector('.text-hint.error');
            if (errorMsg && !errorMsg.hasAttribute('th:if')) {
                errorMsg.remove();
            }
        });
    }

    // Form submission validation
    form.addEventListener('submit', function(e) {
        let isValid = true;
        let errorMessages = [];

        // Validate full name
        if (fullNameInput && !validateFullName(fullNameInput)) {
            isValid = false;
            const errorMsg = fullNameInput.parentElement.querySelector('.text-hint.error');
            if (errorMsg) {
                errorMessages.push(errorMsg.textContent);
            }
        }

        // Validate phone number
        if (phoneInput && phoneInput.value.trim() !== '' && !validatePhone(phoneInput)) {
            isValid = false;
            const errorMsg = phoneInput.parentElement.querySelector('.text-hint.error');
            if (errorMsg) {
                errorMessages.push(errorMsg.textContent);
            }
        }

        if (!isValid) {
            e.preventDefault();
            
            // Show alert with all errors
            if (errorMessages.length > 0) {
                alert('Vui lòng kiểm tra lại thông tin:\n\n' + errorMessages.join('\n'));
            }
            
            // Scroll to first error
            const firstError = form.querySelector('.form-input.error');
            if (firstError) {
                firstError.scrollIntoView({ behavior: 'smooth', block: 'center' });
                firstError.focus();
            }
        }
    });

    function validateFullName(input) {
        const value = input.value.trim();
        const errorContainer = input.parentElement;
        
        // Remove existing error message
        const existingError = errorContainer.querySelector('.text-hint.error:not([th\\:if])');
        if (existingError) {
            existingError.remove();
        }

        if (value === '') {
            showError(input, 'Họ và tên không được để trống');
            return false;
        }

        if (value.length < 2) {
            showError(input, 'Họ và tên phải có ít nhất 2 ký tự');
            return false;
        }

        if (value.length > 100) {
            showError(input, 'Họ và tên không được vượt quá 100 ký tự');
            return false;
        }

        input.classList.remove('error');
        return true;
    }

    function validatePhone(input) {
        const value = input.value.trim();
        const errorContainer = input.parentElement;
        
        // Remove existing error message
        const existingError = errorContainer.querySelector('.text-hint.error:not([th\\:if])');
        if (existingError) {
            existingError.remove();
        }

        // Phone is optional, so empty is valid
        if (value === '') {
            input.classList.remove('error');
            return true;
        }

        const phoneRegex = /^[0-9]{10}$/;
        if (!phoneRegex.test(value)) {
            showError(input, 'Số điện thoại phải có 10 chữ số');
            return false;
        }

        input.classList.remove('error');
        return true;
    }

    function showError(input, message) {
        input.classList.add('error');
        
        const errorP = document.createElement('p');
        errorP.className = 'text-hint error';
        errorP.textContent = message;
        
        input.parentElement.appendChild(errorP);
    }
});
