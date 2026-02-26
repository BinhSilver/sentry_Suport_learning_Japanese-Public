// Get lesson ID, course ID and CSRF token from hidden inputs
const lessonId = document.getElementById('lessonId')?.value;
const courseId = document.getElementById('courseId')?.value;
const isLessonCompleted = document.getElementById('isLessonCompleted')?.value === 'true';
const csrfToken = document.getElementById('csrfToken')?.value;
const csrfHeader = document.getElementById('csrfHeader')?.value;

// Track if completion is in progress to avoid multiple calls
let completionInProgress = false;

/**
 * Mark current lesson as completed (auto-triggered by scroll)
 */
function markLessonCompleted() {
    if (completionInProgress) {
        return; // Prevent multiple simultaneous calls
    }
    
    if (!lessonId) {
        console.error('Lesson ID not found');
        return;
    }
    
    if (!courseId) {
        console.error('Course ID not found');
        return;
    }
    
    if (isLessonCompleted) {
        console.log('Lesson already completed, skipping...');
        return;
    }
    
    completionInProgress = true;
    
    fetch(`/api/progress/complete/${lessonId}`, {
        method: 'POST',
        headers: {
            'Content-Type': 'application/json',
            [csrfHeader]: csrfToken
        }
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            // Show success message - Đã bỏ popup thông báo
            // showNotification('🎉 Chúc mừng! Bạn đã hoàn thành bài học!', 'success');
            
            // Add celebration effect
            celebrateCompletion();
            
            // Update page state to reflect completion
            document.getElementById('isLessonCompleted').value = 'true';
            
            // Show "Next Lesson" button if available
            const nextLessonSection = document.querySelector('.lesson-navigation');
            if (nextLessonSection) {
                nextLessonSection.style.display = 'block';
                nextLessonSection.scrollIntoView({ behavior: 'smooth', block: 'center' });
            }
            
            completionInProgress = false;
        } else {
            showNotification('Lỗi: ' + (data.error || 'Không thể hoàn thành bài học'), 'error');
            completionInProgress = false;
        }
    })
    .catch(error => {
        console.error('Error marking as completed:', error);
        showNotification('Lỗi kết nối. Vui lòng thử lại!', 'error');
        completionInProgress = false;
    });
}

/**
 * Initialize scroll-based completion detection
 * Đã bỏ chức năng tự động hoàn thành khi scroll
 */
function initScrollCompletion() {
    // Chức năng đã bị vô hiệu hóa - không còn completion anchor
    return;
}

// Initialize when page loads - đã vô hiệu hóa
// document.addEventListener('DOMContentLoaded', initScrollCompletion);

/**
 * Show notification message
 */
function showNotification(message, type = 'success') {
    // Remove existing notification if any
    const existingNotification = document.querySelector('.progress-notification');
    if (existingNotification) {
        existingNotification.remove();
    }
    
    // Create notification
    const notification = document.createElement('div');
    notification.className = `progress-notification progress-notification-${type}`;
    notification.textContent = message;
    
    // Add to page - try multiple containers
    const container = document.querySelector('.lesson-completion-section') || 
                      document.querySelector('.lesson-info-card') || 
                      document.body;
    
    if (container) {
        container.appendChild(notification);
        
        // Animate in
        setTimeout(() => {
            notification.classList.add('show');
        }, 10);
        
        // Remove after 3 seconds
        setTimeout(() => {
            notification.classList.remove('show');
            setTimeout(() => {
                notification.remove();
            }, 300);
        }, 3000);
    }
}

/**
 * Celebration effect when completing a lesson
 */
function celebrateCompletion() {
    const progressBar = document.querySelector('.progress-bar');
    if (progressBar) {
        progressBar.classList.add('celebrating');
        setTimeout(() => {
            progressBar.classList.remove('celebrating');
        }, 1000);
    }
}
