// Course Enrollment JavaScript
document.addEventListener('DOMContentLoaded', function() {
    // Get CSRF token
    const csrfToken = window.csrfToken;
    const csrfHeaderName = window.csrfHeaderName || 'X-CSRF-TOKEN';
    
    // Toast elements
    const toast = document.getElementById('enrollment-toast');
    const toastClose = document.querySelector('.toast-close');
    const toastTitle = document.getElementById('toast-title');
    const toastMessage = document.getElementById('toast-message');
    const toastIcon = document.getElementById('toast-icon');
    let toastTimeout;
    
    // Show toast function
    function showToast(title, message, isSuccess) {
        // Clear any existing timeout
        if (toastTimeout) {
            clearTimeout(toastTimeout);
        }
        
        // Remove hide class if present
        toast.classList.remove('hide');
        
        toastTitle.textContent = title;
        toastMessage.textContent = message;
        
        // Set icon based on success/failure
        if (isSuccess) {
            toastIcon.innerHTML = '✓';
            toastIcon.className = 'toast-icon success';
            toastTitle.className = 'toast-title success';
            toast.classList.remove('error');
        } else {
            toastIcon.innerHTML = '✗';
            toastIcon.className = 'toast-icon error';
            toastTitle.className = 'toast-title error';
            toast.classList.add('error');
        }
        
        // Show toast
        toast.style.display = 'block';
        
        // Auto hide after 3 seconds
        toastTimeout = setTimeout(() => {
            hideToast();
        }, 3000);
    }
    
    // Hide toast function
    function hideToast() {
        toast.classList.add('hide');
        setTimeout(() => {
            toast.style.display = 'none';
            toast.classList.remove('hide');
        }, 300); // Wait for animation to complete
    }
    
    // Close toast events
    if (toastClose) {
        toastClose.addEventListener('click', () => {
            if (toastTimeout) {
                clearTimeout(toastTimeout);
            }
            hideToast();
        });
    }
    
    // Handle enroll button clicks
    document.querySelectorAll('.enroll-btn').forEach(function(btn) {
        btn.addEventListener('click', function() {
            const courseId = this.getAttribute('data-course-id');
            enrollCourse(courseId, this);
        });
    });
    
    // Handle unenroll button clicks
    document.querySelectorAll('.unenroll-btn').forEach(function(btn) {
        btn.addEventListener('click', function() {
            const courseId = this.getAttribute('data-course-id');
            unenrollCourse(courseId, this);
        });
    });
    
    // Enroll course function
    function enrollCourse(courseId, button) {
        button.disabled = true;
        button.textContent = 'Enrolling...';
        
        fetch('/courses/enroll/' + courseId, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                [csrfHeaderName]: csrfToken
            },
            credentials: 'include'
        })
        .then(response => {
            if (!response.ok) {
                return response.json().then(data => {
                    throw new Error(data.message || 'Enrollment failed');
                });
            }
            return response.json();
        })
        .then(result => {
            if (result.success) {
                showToast('Success', result.message, true);
                // Toggle buttons
                button.style.display = 'none';
                const unenrollBtn = document.getElementById('unenroll-btn-' + courseId);
                if (unenrollBtn) {
                    unenrollBtn.style.display = 'block';
                }
            } else {
                showToast('Error', result.message, false);
                button.disabled = false;
                button.textContent = 'Enroll';
            }
        })
        .catch(error => {
            showToast('Error', 'Enrollment failed: ' + error.message, false);
            button.disabled = false;
            button.textContent = 'Enroll';
        });
    }
    
    // Unenroll course function
    function unenrollCourse(courseId, button) {
        button.disabled = true;
        button.textContent = 'Unenrolling...';
        
        fetch('/courses/unenroll/' + courseId, {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json',
                [csrfHeaderName]: csrfToken
            },
            credentials: 'include'
        })
        .then(response => {
            if (!response.ok) {
                return response.json().then(data => {
                    throw new Error(data.message || 'Unenrollment failed');
                });
            }
            return response.json();
        })
        .then(result => {
            if (result.success) {
                showToast('Success', result.message, true);
                // Toggle buttons
                button.style.display = 'none';
                const enrollBtn = document.getElementById('enroll-btn-' + courseId);
                if (enrollBtn) {
                    enrollBtn.style.display = 'block';
                }
            } else {
                showToast('Error', result.message, false);
                button.disabled = false;
                button.textContent = 'Unenroll';
            }
        })
        .catch(error => {
            showToast('Error', 'Unenrollment failed: ' + error.message, false);
            button.disabled = false;
            button.textContent = 'Unenroll';
        });
    }
});

