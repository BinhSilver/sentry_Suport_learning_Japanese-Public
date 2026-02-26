/**
 * file static/js/course-form.js
 * Course Form JavaScript
 * Handles image preview, character counter, and form enhancements
 */

// I18N helper function
function getMsg(key) {
    const main = document.querySelector("main");
    if (!main) return key;

    const msgKey = `data-msg-${key.replace(/\./g, '-')}`;
    return main.getAttribute(msgKey) || key;
}

document.addEventListener('DOMContentLoaded', function() {
    const imageFileInput = document.getElementById('imageFileInput');
    const imagePreview = document.getElementById('imagePreview');
    const descriptionTextarea = document.getElementById('description');
    const descCount = document.getElementById('descCount');

    // ============================
    // 🔹 IMAGE PREVIEW
    // ============================
    if (imageFileInput && imagePreview) {
        imageFileInput.addEventListener('change', function(e) {
            const file = e.target.files[0];

            imagePreview.innerHTML = ''; // Clear old preview
            if (!file) return;

            // Validate file size (10MB)
            const maxSize = 10 * 1024 * 1024;
            if (file.size > maxSize) {
                showImageError(getMsg('course.form.js.image-size-error'));
                imageFileInput.value = '';
                return;
            }

            // Validate file type
            const allowed = ['image/jpeg', 'image/jpg', 'image/png', 'image/gif', 'image/webp'];
            if (!allowed.includes(file.type)) {
                showImageError(getMsg('course.form.js.invalid-file-type'));
                imageFileInput.value = '';
                return;
            }

            // Preview image
            const reader = new FileReader();
            reader.onload = function(e) {
                imagePreview.innerHTML = `
                    <div class="image-preview-container">
                        <div class="image-preview-content">
                            <img src="${e.target.result}" 
                                 alt="Preview" 
                                 class="image-preview-img" />
                            <div class="image-preview-info">
                                <div class="image-preview-name">${file.name}</div>
                                <div class="image-preview-size">${formatFileSize(file.size)}</div>
                            </div>
                            <button type="button"
                                    onclick="clearImageInput()"
                                    class="image-remove-btn">
                                ${getMsg('course.form.js.remove-image')}
                            </button>
                        </div>
                    </div>
                `;
            };
            reader.readAsDataURL(file);
        });
    }

    // ============================
    // 🔹 DESCRIPTION CHAR COUNTER
    // ============================
    if (descriptionTextarea && descCount) {
        function updateCharCount() {
            const length = descriptionTextarea.value.length;
            descCount.textContent = length;
        }

        descriptionTextarea.addEventListener('input', updateCharCount);
        updateCharCount();
    }

    // Helper to show error
    function showImageError(message) {
        if (!imagePreview) return;
        imagePreview.innerHTML = `
            <div class="image-error">
                <strong>${getMsg('course.form.js.error')}</strong> ${message}
            </div>
        `;
    }

    // Format file size
    function formatFileSize(bytes) {
        if (bytes < 1024) return bytes + ' B';
        if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(2) + ' KB';
        return (bytes / (1024 * 1024)).toFixed(2) + ' MB';
    }

    // Global remove
    window.clearImageInput = function() {
        if (imageFileInput) imageFileInput.value = '';
        if (imagePreview) imagePreview.innerHTML = '';
    };
});
