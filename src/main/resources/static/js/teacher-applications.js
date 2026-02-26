// Teacher Applications Management JavaScript

(function() {
    'use strict';
    
    // Get CSRF token
    const csrfToken = document.querySelector('meta[name="_csrf"]')?.getAttribute('content');
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content');
    
    if (!csrfToken || !csrfHeader) {
        console.error('CSRF token not found');
        return;
    }
    
    // Approve application
    window.approveApplication = function(applicationId) {
        if (!confirm(getI18nMessage('teacher.applications.confirm.approve'))) {
            return;
        }
        
        const formData = new FormData();
        formData.append('applicationId', applicationId);
        
        fetch('/Admin/teacherApplications/approve', {
            method: 'POST',
            headers: {
                [csrfHeader]: csrfToken
            },
            body: formData
        })
        .then(response => {
            if (!response.ok) {
                if (response.status === 403) {
                    throw new Error('Forbidden: Bạn không có quyền thực hiện thao tác này');
                }
                throw new Error('HTTP error! status: ' + response.status);
            }
            return response.json();
        })
        .then(data => {
            if (data.success) {
                alert(getI18nMessage('teacher.applications.success.approve'));
                location.reload();
            } else {
                alert(getI18nMessage('teacher.applications.error.action') + ': ' + (data.message || ''));
            }
        })
        .catch(error => {
            console.error('Error:', error);
            alert(error.message || getI18nMessage('teacher.applications.error.server'));
        });
    };
    
    // Show reject modal
    window.showRejectModal = function(applicationId) {
        document.getElementById('rejectApplicationId').value = applicationId;
        document.getElementById('rejectionReason').value = '';
        document.getElementById('rejectModal').classList.add('active');
    };
    
    // Close reject modal
    window.closeRejectModal = function() {
        document.getElementById('rejectModal').classList.remove('active');
        document.getElementById('rejectForm').reset();
    };
    
    // Handle reject form submission
    const rejectForm = document.getElementById('rejectForm');
    if (rejectForm) {
        rejectForm.addEventListener('submit', function(e) {
            e.preventDefault();
            
            const applicationId = document.getElementById('rejectApplicationId').value;
            const rejectionReason = document.getElementById('rejectionReason').value.trim();
            
            if (!rejectionReason) {
                alert(getI18nMessage('teacher.applications.error.reason.required'));
                return;
            }
            
            const formData = new FormData();
            formData.append('applicationId', applicationId);
            formData.append('rejectionReason', rejectionReason);
            
            fetch('/Admin/teacherApplications/reject', {
                method: 'POST',
                headers: {
                    [csrfHeader]: csrfToken
                },
                body: formData
            })
            .then(response => {
                if (!response.ok) {
                    if (response.status === 403) {
                        throw new Error('Forbidden: Bạn không có quyền thực hiện thao tác này');
                    }
                    throw new Error('HTTP error! status: ' + response.status);
                }
                return response.json();
            })
            .then(data => {
                if (data.success) {
                    alert(getI18nMessage('teacher.applications.success.reject'));
                    location.reload();
                } else {
                    alert(getI18nMessage('teacher.applications.error.action') + ': ' + (data.message || ''));
                }
            })
            .catch(error => {
                console.error('Error:', error);
                alert(error.message || getI18nMessage('teacher.applications.error.server'));
            });
        });
    }
    
    // Close modal when clicking outside
    const rejectModal = document.getElementById('rejectModal');
    if (rejectModal) {
        rejectModal.addEventListener('click', function(e) {
            if (e.target === this) {
                closeRejectModal();
            }
        });
    }
    
    // Show history modal
    window.showHistoryModal = function(userId, fullName) {
        const historyModal = document.getElementById('historyModal');
        const historyModalTitle = document.getElementById('historyModalTitle');
        const historyLoading = document.getElementById('historyLoading');
        const historyContent = document.getElementById('historyContent');
        const historyEmpty = document.getElementById('historyEmpty');
        const historyTableBody = document.getElementById('historyTableBody');
        
        if (!historyModal) return;
        
        // Set title with i18n
        const historyTitle = getI18nMessage('teacher.applications.history.title') || 'Application History';
        historyModalTitle.textContent = `${historyTitle} – ${fullName}`;
        
        // Show modal
        historyModal.classList.add('active');
        
        // Show loading
        historyLoading.style.display = 'flex';
        historyContent.style.display = 'none';
        historyEmpty.style.display = 'none';
        historyTableBody.innerHTML = '';
        
        // Fetch history
        fetch(`/Admin/teacherApplications/history/${userId}`)
            .then(response => {
                if (!response.ok) {
                    throw new Error('Failed to load history');
                }
                return response.json();
            })
            .then(data => {
                historyLoading.style.display = 'none';
                
                if (data.success && data.data && data.data.length > 0) {
                    historyContent.style.display = 'block';
                    renderHistoryTable(data.data);
                } else {
                    historyEmpty.style.display = 'block';
                }
            })
            .catch(error => {
                console.error('Error loading history:', error);
                historyLoading.style.display = 'none';
                historyEmpty.style.display = 'block';
                const emptyText = historyEmpty.querySelector('p');
                if (emptyText) {
                    emptyText.textContent = getI18nMessage('teacher.applications.history.empty');
                }
            });
    };
    
    // Close history modal
    window.closeHistoryModal = function() {
        const historyModal = document.getElementById('historyModal');
        if (historyModal) {
            historyModal.classList.remove('active');
        }
    };
    
    // Render history table
    function renderHistoryTable(history) {
        const tbody = document.getElementById('historyTableBody');
        if (!tbody) return;
        
        tbody.innerHTML = history.map(item => {
            const status = item.status || 'PENDING';
            const statusClass = status.toLowerCase();
            // Get i18n status text
            let statusText = '';
            if (status === 'APPROVED') {
                statusText = getI18nMessage('teacher.applications.filter.approved') || 'APPROVED';
            } else if (status === 'REJECTED') {
                statusText = getI18nMessage('teacher.applications.filter.rejected') || 'REJECTED';
            } else {
                statusText = getI18nMessage('teacher.applications.filter.pending') || 'PENDING';
            }
            
            const submittedAt = item.submittedAt ? formatDateTime(item.submittedAt) : '–';
            const reviewedAt = item.reviewedAt ? formatDateTime(item.reviewedAt) : '–';
            const reviewedBy = item.reviewedByName || '–';
            const rejectionReason = item.rejectionReason || '';
            const viewPdfText = getI18nMessage('teacher.applications.view.pdf') || 'View PDF';
            
            return `
                <tr class="status-${statusClass}">
                    <td>
                        <span class="version-badge">v${item.version}</span>
                    </td>
                    <td>
                        <span class="status-badge ${statusClass}">${statusText}</span>
                    </td>
                    <td>${submittedAt}</td>
                    <td>${reviewedBy}</td>
                    <td>${reviewedAt}</td>
                    <td>
                        <div class="rejection-reason">${rejectionReason || '–'}</div>
                    </td>
                    <td>
                        <a href="${item.certificateURL}" target="_blank" class="btn-view-pdf">
                            <svg class="btn-icon" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 20 20" fill="currentColor">
                                <path fill-rule="evenodd" d="M6 2a2 2 0 00-2 2v12a2 2 0 002 2h8a2 2 0 002-2V7.414A2 2 0 0015.414 6L12 2.586A2 2 0 0010.586 2H6zm5 6a1 1 0 10-2 0v3.586l-1.293-1.293a1 1 0 10-1.414 1.414l3 3a1 1 0 001.414 0l3-3a1 1 0 00-1.414-1.414L11 11.586V8z" clip-rule="evenodd"/>
                            </svg>
                            <span>${viewPdfText}</span>
                        </a>
                    </td>
                </tr>
            `;
        }).join('');
    }
    
    // Format datetime
    function formatDateTime(dateTimeString) {
        if (!dateTimeString) return '–';
        try {
            const date = new Date(dateTimeString);
            const day = String(date.getDate()).padStart(2, '0');
            const month = String(date.getMonth() + 1).padStart(2, '0');
            const year = date.getFullYear();
            const hours = String(date.getHours()).padStart(2, '0');
            const minutes = String(date.getMinutes()).padStart(2, '0');
            return `${day}/${month}/${year} ${hours}:${minutes}`;
        } catch (e) {
            return dateTimeString;
        }
    }
    
    // Close history modal when clicking outside
    const historyModal = document.getElementById('historyModal');
    if (historyModal) {
        historyModal.addEventListener('click', function(e) {
            if (e.target === this) {
                closeHistoryModal();
            }
        });
    }
    
    // Close modal on Escape key
    document.addEventListener('keydown', function(e) {
        if (e.key === 'Escape') {
            closeRejectModal();
            closeHistoryModal();
        }
    });
    
    // Helper function to get i18n messages (fallback to key if not found)
    function getI18nMessage(key) {
        // Try to get from window.i18nData or use key as fallback
        if (window.i18nData && window.i18nData[key]) {
            return window.i18nData[key];
        }
        return key;
    }
})();

