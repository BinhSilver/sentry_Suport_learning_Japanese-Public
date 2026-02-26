/**
 * Password Show/Hide Checkbox Handler - Common utility
 * Xử lý checkbox hiển thị mật khẩu cho tất cả các trang (login, register, change-password, forgot-password)
 */
(function() {
    'use strict';

    /**
     * Khởi tạo checkbox hiển thị mật khẩu
     * @param {string} checkboxId - ID của checkbox
     * @param {string|Array} targetIds - ID của input(s) cần toggle, có thể là string hoặc array
     */
    function initPasswordCheckbox(checkboxId, targetIds) {
        const checkbox = document.getElementById(checkboxId);
        if (!checkbox) return;

        // Chuyển targetIds thành array nếu là string
        const targets = Array.isArray(targetIds) ? targetIds : [targetIds];
        
        // Chỉ thêm event listener một lần
        if (checkbox.dataset.initialized === 'true') {
            return;
        }
        
        checkbox.dataset.initialized = 'true';
        
        checkbox.addEventListener('change', function() {
            const isChecked = this.checked;
            
            // Toggle tất cả các input được chỉ định
            targets.forEach(targetId => {
                const input = document.getElementById(targetId);
                if (input) {
                    input.type = isChecked ? 'text' : 'password';
                }
            });
        });
    }

    /**
     * Tự động tìm và khởi tạo các checkbox có data-targets attribute
     */
    function initAutoPasswordCheckboxes() {
        document.querySelectorAll('[data-password-checkbox]').forEach(checkbox => {
            if (checkbox.dataset.initialized === 'true') {
                return;
            }
            
            const targetIds = checkbox.getAttribute('data-targets');
            if (!targetIds) return;
            
            // Parse targetIds (có thể là comma-separated hoặc space-separated)
            const targets = targetIds.split(/[,\s]+/).filter(id => id.trim());
            
            checkbox.dataset.initialized = 'true';
            
            checkbox.addEventListener('change', function() {
                const isChecked = this.checked;
                
                targets.forEach(targetId => {
                    const input = document.getElementById(targetId.trim());
                    if (input) {
                        input.type = isChecked ? 'text' : 'password';
                    }
                });
            });
        });
    }

    // Khởi tạo khi DOM ready
    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', function() {
            initAutoPasswordCheckboxes();
        });
    } else {
        // DOM đã sẵn sàng
        initAutoPasswordCheckboxes();
    }

    // Export functions để có thể gọi thủ công nếu cần
    window.initPasswordCheckbox = initPasswordCheckbox;
    window.initAutoPasswordCheckboxes = initAutoPasswordCheckboxes;
})();
