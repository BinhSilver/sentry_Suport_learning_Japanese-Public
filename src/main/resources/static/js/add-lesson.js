/**
 * File upload preview and validation for Lesson form
 */

document.addEventListener('DOMContentLoaded', function() {
    const fileInput = document.getElementById('fileInput');
    const filePreview = document.getElementById('filePreview');

    if (!fileInput || !filePreview) {
        return;
    }

    // Allowed file types
    const allowedExtensions = ['.pdf', '.docx', '.doc', '.mp4', '.txt'];
    const maxFileSize = 50 * 1024 * 1024; // 50MB in bytes

    fileInput.addEventListener('change', function(e) {
        const file = e.target.files[0];
        
        // Clear previous preview
        filePreview.innerHTML = '';

        if (!file) {
            return;
        }

        // Validate file size
        if (file.size > maxFileSize) {
            showError('File size exceeds maximum allowed size of 50MB');
            fileInput.value = '';
            return;
        }

        // Validate file extension
        const fileName = file.name.toLowerCase();
        const hasValidExtension = allowedExtensions.some(ext => fileName.endsWith(ext));

        if (!hasValidExtension) {
            showError('File type not allowed. Allowed types: PDF, DOCX, DOC, MP4, TXT');
            fileInput.value = '';
            return;
        }

        // Show file preview
        showFilePreview(file);
    });

    function showFilePreview(file) {
        const fileSize = formatFileSize(file.size);
        const fileType = getFileTypeIcon(file.name);

        const previewHTML = `
            <div style="padding: 0.75rem; background: #f3f4f6; border-radius: 0.375rem; border: 1px solid #e5e7eb;">
                <div style="display: flex; align-items: center; gap: 0.75rem;">
                    <span style="font-size: 1.5rem;">${fileType.icon}</span>
                    <div style="flex: 1;">
                        <div style="font-weight: 500; color: #111827;">${file.name}</div>
                        <div style="font-size: 0.875rem; color: #6b7280;">${fileSize}</div>
                    </div>
                    <button type="button" 
                            onclick="clearFileInput()" 
                            style="padding: 0.25rem 0.5rem; background: #ef4444; color: white; border: none; border-radius: 0.25rem; cursor: pointer; font-size: 0.875rem;">
                        Remove
                    </button>
                </div>
            </div>
        `;

        filePreview.innerHTML = previewHTML;
    }

    function showError(message) {
        const errorHTML = `
            <div style="padding: 0.75rem; background: #fee2e2; color: #991b1b; border-radius: 0.375rem; border: 1px solid #fecaca;">
                <strong>Error:</strong> ${message}
            </div>
        `;
        filePreview.innerHTML = errorHTML;
    }

    function formatFileSize(bytes) {
        if (bytes < 1024) {
            return bytes + ' B';
        } else if (bytes < 1024 * 1024) {
            return (bytes / 1024).toFixed(2) + ' KB';
        } else {
            return (bytes / (1024 * 1024)).toFixed(2) + ' MB';
        }
    }

    function getFileTypeIcon(fileName) {
        const lowerName = fileName.toLowerCase();
        if (lowerName.endsWith('.pdf')) {
            return { icon: '📄', type: 'PDF' };
        } else if (lowerName.endsWith('.docx') || lowerName.endsWith('.doc')) {
            return { icon: '📝', type: 'Word' };
        } else if (lowerName.endsWith('.mp4')) {
            return { icon: '🎥', type: 'Video' };
        } else if (lowerName.endsWith('.txt')) {
            return { icon: '📋', type: 'Text' };
        }
        return { icon: '📎', type: 'File' };
    }

    // Global function to clear file input
    window.clearFileInput = function() {
        fileInput.value = '';
        filePreview.innerHTML = '';
    };
});

