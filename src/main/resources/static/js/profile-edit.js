// Profile Edit JavaScript - Avatar and Certificate Preview

(function() {
    'use strict';
    
    // Get i18n messages from data attribute
    function getI18nMessage(key) {
        const i18nData = document.getElementById('i18n-profile-edit');
        if (i18nData) {
            try {
                const data = JSON.parse(i18nData.textContent || '{}');
                return data[key] || key;
            } catch (e) {
                console.error('Error parsing i18n data:', e);
            }
        }
        return key;
    }
    
    // Preview avatar
    window.previewAvatar = function(event) {
        const file = event.target.files[0];
        if (file) {
            // Check file size (5MB)
            if (file.size > 5 * 1024 * 1024) {
                alert(getI18nMessage('profileEdit.avatar.error.size'));
                event.target.value = '';
                return;
            }

            // Check file type
            if (!file.type.startsWith('image/')) {
                alert(getI18nMessage('profileEdit.avatar.error.type'));
                event.target.value = '';
                return;
            }

            // Check file dimensions (optional - max 4000x4000)
            const img = new Image();
            img.onload = function() {
                if (this.width > 4000 || this.height > 4000) {
                    alert(getI18nMessage('profileEdit.avatar.error.dimensions'));
                    event.target.value = '';
                    return;
                }
            };

            const reader = new FileReader();
            reader.onload = function(e) {
                img.src = e.target.result;
                
                const preview = document.getElementById('avatarPreview');
                const placeholder = document.getElementById('avatarPlaceholder');
                
                if (!preview) {
                    // Create img element if doesn't exist
                    const imgElement = document.createElement('img');
                    imgElement.id = 'avatarPreview';
                    imgElement.src = e.target.result;
                    imgElement.alt = 'Avatar Preview';
                    
                    const container = document.querySelector('.avatar-preview');
                    if (placeholder) placeholder.style.display = 'none';
                    container.appendChild(imgElement);
                } else {
                    preview.src = e.target.result;
                    preview.style.display = 'block';
                    if (placeholder) placeholder.style.display = 'none';
                }
            };
            reader.readAsDataURL(file);
        }
    };
    
    // Preview certificate (for teachers)
    window.previewCertificate = function(event) {
        const file = event.target.files[0];
        const fileNameDisplay = document.getElementById('certificateFileName');
        
        if (file) {
            // Check file size (10MB)
            if (file.size > 10 * 1024 * 1024) {
                alert(getI18nMessage('profileEdit.certificate.error.size'));
                event.target.value = '';
                if (fileNameDisplay) fileNameDisplay.style.display = 'none';
                return;
            }

            // Check file type (PDF only)
            if (file.type !== 'application/pdf') {
                alert(getI18nMessage('profileEdit.certificate.error.type'));
                event.target.value = '';
                if (fileNameDisplay) fileNameDisplay.style.display = 'none';
                return;
            }

            // Display file name
            if (fileNameDisplay) {
                fileNameDisplay.textContent = getI18nMessage('profileEdit.certificate.selected') + ': ' + file.name;
                fileNameDisplay.style.display = 'block';
            }
        } else {
            if (fileNameDisplay) fileNameDisplay.style.display = 'none';
        }
    };
    
    // Preview certificate for teacher application (for non-teachers)
    window.previewCertificateTeacher = function(event) {
        const file = event.target.files[0];
        const fileNameDisplay = document.getElementById('certificateTeacherFileName');
        const fileNameText = fileNameDisplay ? fileNameDisplay.querySelector('.file-name-text') : null;
        const fileInputLabel = document.getElementById('fileInputLabelTeacher');
        
        if (file) {
            // Check file size (10MB)
            if (file.size > 10 * 1024 * 1024) {
                const sizeMB = (file.size / (1024 * 1024)).toFixed(2);
                alert(getI18nMessage('profileEdit.teacher.application.certificate.error.size').replace('{0}', sizeMB));
                event.target.value = '';
                // Ẩn tên file và hiển thị lại label
                if (fileNameDisplay) {
                    fileNameDisplay.style.display = 'none';
                }
                if (fileInputLabel) {
                    fileInputLabel.style.display = 'flex';
                }
                return;
            }

            // Check file type (PDF only)
            if (file.type !== 'application/pdf' && !file.name.toLowerCase().endsWith('.pdf')) {
                alert(getI18nMessage('profileEdit.teacher.application.certificate.error.type'));
                event.target.value = '';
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
        } else {
            // Ẩn tên file và hiển thị lại label nếu không có file
            if (fileNameDisplay) {
                fileNameDisplay.style.display = 'none';
            }
            if (fileInputLabel) {
                fileInputLabel.style.display = 'flex';
            }
        }
    };
    
    // Function to clear certificate teacher file
    window.clearCertificateTeacherFile = function() {
        const certificateInput = document.getElementById('certificateFileTeacher');
        const fileNameDisplay = document.getElementById('certificateTeacherFileName');
        const fileInputLabel = document.getElementById('fileInputLabelTeacher');
        
        if (certificateInput) {
            certificateInput.value = '';
        }
        if (fileNameDisplay) {
            fileNameDisplay.style.display = 'none';
        }
        if (fileInputLabel) {
            fileInputLabel.style.display = 'flex';
        }
    };
    
    // Scroll to error message if exists
    document.addEventListener('DOMContentLoaded', function() {
        const errorAlert = document.querySelector('.alert-error');
        if (errorAlert) {
            errorAlert.scrollIntoView({ behavior: 'smooth', block: 'center' });
            
            // Also scroll to first error field
            setTimeout(function() {
                const firstErrorField = document.querySelector('.form-input.error');
                if (firstErrorField) {
                    firstErrorField.focus();
                }
            }, 500);
        }
    });
})();

