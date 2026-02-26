// Sale Management Page JavaScript

// Global variables
let revenueChart = null;
let paymentCountsChart = null;
let currentPaymentsPage = 0;
let paymentsPageSize = 5;
let totalPaymentsPages = 1;
let searchOrderCode = null;

/**
 * Format currency to Vietnamese Dong
 * @param {number} value - Amount to format
 * @returns {string} Formatted currency string
 */
function formatCurrency(value) {
    return new Intl.NumberFormat('vi-VN', {
        style: 'currency',
        currency: 'VND'
    }).format(value);
}

/**
 * Fetch and display summary statistics
 */
function fetchSummaryStats() {
    $.get('/api/admin/summary-stats', function(data) {
        $('#totalUsers').text(data.totalUsers || 0);
        $('#totalRevenue').text(formatCurrency(data.totalRevenue || 0));
        $('#premiumThisMonth').text(data.premiumThisMonth || 0);
        // New payment status stats
        $('#successfulPayments').text(data.successfulPayments || 0);
        $('#failedPayments').text(data.failedPayments || 0);
        $('#pendingPayments').text(data.pendingPayments || 0);
    }).fail(function() {
        $('#totalUsers').text('Error');
        $('#totalRevenue').text('Error');
        $('#premiumThisMonth').text('Error');
        $('#successfulPayments').text('Error');
        $('#failedPayments').text('Error');
        $('#pendingPayments').text('Error');
    });
}

/**
 * Initialize revenue chart
 */
function initRevenueChart() {
    const revenueCtx = document.getElementById('revenueGrowthChart');
    if (!revenueCtx) return;

    revenueChart = new Chart(revenueCtx.getContext('2d'), {
        type: 'bar',
        data: {
            labels: [],
            datasets: [{
                label: window.i18n?.sale?.revenue || 'Doanh thu',
                data: [],
                backgroundColor: 'rgba(75, 192, 192, 0.5)',
                borderColor: 'rgba(75, 192, 192, 1)',
                borderWidth: 1
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: {
                y: {
                    beginAtZero: true,
                    ticks: {
                        color: '#cbd5e1'
                    },
                    grid: {
                        color: 'rgba(255, 255, 255, 0.1)'
                    }
                },
                x: {
                    ticks: {
                        color: '#cbd5e1'
                    },
                    grid: {
                        color: 'rgba(255, 255, 255, 0.1)'
                    }
                }
            },
            plugins: {
                legend: {
                    labels: {
                        color: '#cbd5e1'
                    }
                }
            }
        }
    });
}

/**
 * Fetch revenue chart data
 * @param {string} period - Time period: 'month' or 'year'
 */
async function fetchRevenueChartData(period) {
    if (!revenueChart) return;

    const validPeriod = period || 'month';
    const url = '/api/admin/revenue-growth?period=' + validPeriod + '&t=' + Date.now();
    try {
        const response = await fetch(url, { cache: 'no-store' });
        if (!response.ok) throw new Error('API Error');
        const data = await response.json();
        const labels = data.map(item => item.period || 'Undefined');
        const growth = data.map(item => item.growth || 0);
        revenueChart.data.labels = labels;
        revenueChart.data.datasets[0].data = growth;
        revenueChart.update();
    } catch (error) {
        console.error('Error fetching revenue data:', error);
        revenueChart.data.labels = ['Error'];
        revenueChart.data.datasets[0].data = [0];
        revenueChart.update();
    }
}

/**
 * Initialize payment counts chart
 */
function initPaymentCountsChart() {
    const paymentCountsCtx = document.getElementById('paymentCountsChart');
    if (!paymentCountsCtx) {
        console.error('Payment counts chart canvas not found');
        return;
    }

    console.log('Initializing payment counts chart');
    paymentCountsChart = new Chart(paymentCountsCtx.getContext('2d'), {
        type: 'bar',
        data: {
            labels: [],
            datasets: [
                {
                    label: window.i18n?.sale?.statusSuccess || 'Thành công',
                    data: [],
                    backgroundColor: 'rgba(16, 185, 129, 0.5)',
                    borderColor: 'rgba(16, 185, 129, 1)',
                    borderWidth: 1
                },
                {
                    label: window.i18n?.sale?.statusPending || 'Đang xử lý',
                    data: [],
                    backgroundColor: 'rgba(251, 191, 36, 0.5)',
                    borderColor: 'rgba(251, 191, 36, 1)',
                    borderWidth: 1
                },
                {
                    label: window.i18n?.sale?.statusFailed || 'Thất bại/Huỷ',
                    data: [],
                    backgroundColor: 'rgba(239, 68, 68, 0.5)',
                    borderColor: 'rgba(239, 68, 68, 1)',
                    borderWidth: 1
                }
            ]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: {
                y: {
                    beginAtZero: true,
                    stacked: false,
                    ticks: {
                        color: '#cbd5e1',
                        stepSize: 1
                    },
                    grid: {
                        color: 'rgba(255, 255, 255, 0.1)'
                    }
                },
                x: {
                    stacked: false,
                    ticks: {
                        color: '#cbd5e1'
                    },
                    grid: {
                        color: 'rgba(255, 255, 255, 0.1)'
                    }
                }
            },
            plugins: {
                legend: {
                    labels: {
                        color: '#cbd5e1'
                    }
                },
                tooltip: {
                    mode: 'index',
                    intersect: false
                }
            }
        }
    });
}

/**
 * Fetch payment counts chart data
 * @param {string} period - Time period: 'month' or 'year'
 */
async function fetchPaymentCountsChartData(period) {
    if (!paymentCountsChart) {
        console.error('Payment counts chart not initialized');
        return;
    }

    const validPeriod = period || 'month';
    const url = '/api/admin/payment-counts?period=' + validPeriod + '&t=' + Date.now();
    console.log('Fetching payment counts data from:', url);
    
    try {
        const response = await fetch(url, { cache: 'no-store' });
        console.log('Payment counts API response status:', response.status);
        
        if (!response.ok) {
            const errorText = await response.text();
            console.error('API Error:', response.status, errorText);
            throw new Error('API Error: ' + response.status + ' - ' + errorText);
        }
        
        const data = await response.json();
        console.log('Payment counts data received:', data);
        
        if (!data || data.length === 0) {
            console.warn('No payment counts data available');
            paymentCountsChart.data.labels = [window.i18n?.sale?.noData || 'Không có dữ liệu'];
            paymentCountsChart.data.datasets[0].data = [0];
            paymentCountsChart.data.datasets[1].data = [0];
            paymentCountsChart.data.datasets[2].data = [0];
            paymentCountsChart.update();
            return;
        }
        
        const labels = data.map(item => item.period || 'Undefined');
        const successful = data.map(item => (item.successful != null ? item.successful : 0));
        const pending = data.map(item => (item.pending != null ? item.pending : 0));
        const failed = data.map(item => (item.failed != null ? item.failed : 0));
        
        console.log('Chart data - Labels:', labels);
        console.log('Chart data - Successful:', successful);
        console.log('Chart data - Pending:', pending);
        console.log('Chart data - Failed:', failed);
        
        paymentCountsChart.data.labels = labels;
        paymentCountsChart.data.datasets[0].data = successful;
        paymentCountsChart.data.datasets[1].data = pending;
        paymentCountsChart.data.datasets[2].data = failed;
        paymentCountsChart.update();
    } catch (error) {
        console.error('Error fetching payment counts data:', error);
        paymentCountsChart.data.labels = [window.i18n?.sale?.error || 'Lỗi'];
        paymentCountsChart.data.datasets[0].data = [0];
        paymentCountsChart.data.datasets[1].data = [0];
        paymentCountsChart.data.datasets[2].data = [0];
        paymentCountsChart.update();
    }
}

/**
 * Open create plan modal
 */
function openCreateModal() {
    $('#planModalLabel').text(window.i18n?.sale?.createPlan || 'Tạo mới Premium Plan');
    $('#planForm').attr('action', '/sale/plans/create');
    $('#planId').val('');
    $('#planName').val('');
    $('#price').val('');
    $('#durationInMonths').val('');
    $('#description').val('');
    $('.text-danger').text('');
}

/**
 * Open edit plan modal
 * @param {number} planId - ID of the plan to edit
 */
async function openEditModal(planId) {
    try {
        const response = await fetch('/sale/plans/' + planId, {
            credentials: 'include' // Quan trọng: gửi cookies (JWT token)
        });
        if (!response.ok) {
            if (response.status === 403) {
                throw new Error(window.i18n?.sale?.noPermission || 'Bạn không có quyền truy cập. Vui lòng đăng nhập lại.');
            }
            throw new Error(window.i18n?.sale?.planNotFound || 'Không tìm thấy plan');
        }
        const plan = await response.json();
        
        $('#planModalLabel').text(window.i18n?.sale?.editPlan || 'Chỉnh sửa Premium Plan');
        $('#planForm').attr('action', '/sale/plans/update/' + planId);
        $('#planId').val(plan.planID);
        $('#planName').val(plan.planName);
        // Đảm bảo giá được hiển thị đúng (BigDecimal từ database)
        $('#price').val(plan.price ? parseFloat(plan.price).toFixed(2) : '');
        $('#durationInMonths').val(plan.durationInMonths);
        $('#description').val(plan.description || '');
        $('.text-danger').text('');
        
        const modal = new bootstrap.Modal(document.getElementById('planModal'));
        modal.show();
    } catch (error) {
        const errorMsg = (window.i18n?.sale?.loadPlanError || 'Lỗi khi tải thông tin plan: ') + error.message;
        alert(errorMsg);
        console.error('Error loading plan:', error);
    }
}

/**
 * Delete premium plan
 * @param {number} planId - ID of the plan to delete
 */
function deletePlan(planId) {
    if (confirm(window.i18n?.sale?.confirmDelete || 'Bạn có chắc chắn muốn xóa premium plan này?')) {
        const form = document.createElement('form');
        form.method = 'POST';
        form.action = '/sale/plans/delete/' + planId;
        
        const csrfInput = document.createElement('input');
        csrfInput.type = 'hidden';
        csrfInput.name = '_csrf';
        csrfInput.value = document.getElementById('csrf-token').value;
        form.appendChild(csrfInput);
        
        document.body.appendChild(form);
        form.submit();
    }
}

/**
 * Format payment status with color badge
 */
function formatPaymentStatus(status) {
    const statusUpper = (status || '').toUpperCase();
    let badgeClass = 'status-badge';
    let statusText = status || 'UNKNOWN';
    
    if (statusUpper === 'PAID' || statusUpper === 'COMPLETED') {
        badgeClass += ' status-success';
        statusText = window.i18n?.sale?.statusSuccess || 'Thành công';
    } else if (statusUpper === 'PENDING') {
        badgeClass += ' status-pending';
        statusText = window.i18n?.sale?.statusPending || 'Đang xử lý';
    } else if (statusUpper === 'CANCELLED' || statusUpper === 'CANCELED') {
        badgeClass += ' status-failed';
        statusText = window.i18n?.sale?.statusCancelled || 'Đã hủy';
    } else {
        badgeClass += ' status-failed';
        statusText = window.i18n?.sale?.statusFailed || 'Thất bại/Huỷ';
    }
    
    return `<span class="${badgeClass}">${statusText}</span>`;
}

/**
 * Format date to readable format
 */
function formatDate(dateString) {
    if (!dateString) return 'N/A';
    try {
        const date = new Date(dateString);
        return date.toLocaleDateString('vi-VN', {
            year: 'numeric',
            month: '2-digit',
            day: '2-digit',
            hour: '2-digit',
            minute: '2-digit'
        });
    } catch (e) {
        return dateString;
    }
}

/**
 * Fetch and display payments list
 */
function fetchPayments(page = 0) {
    let url = `/api/admin/payments?page=${page}&size=${paymentsPageSize}`;
    
    // Add orderCode parameter if searching
    if (searchOrderCode) {
        url += `&orderCode=${searchOrderCode}`;
    }
    
    $.get(url)
        .done(function(data) {
            const tbody = $('#paymentsTableBody');
            tbody.empty();
            
            if (!data.content || data.content.length === 0) {
                tbody.append(`
                    <tr>
                        <td colspan="8" class="text-center text-slate-400 py-8">
                            ${window.i18n?.sale?.noPayments || 'Chưa có giao dịch nào.'}
                        </td>
                    </tr>
                `);
                $('#paymentsPagination').hide();
                return;
            }
            
            // Render payments
            data.content.forEach(function(payment) {
                const row = `
                    <tr>
                        <td>${payment.paymentID || 'N/A'}</td>
                        <td>${payment.orderCode || 'N/A'}</td>
                        <td>${payment.userName || 'N/A'}</td>
                        <td>${payment.userEmail || 'N/A'}</td>
                        <td>${payment.planName || 'N/A'}</td>
                        <td>${formatCurrency(payment.price || 0)}</td>
                        <td>${formatPaymentStatus(payment.status)}</td>
                        <td>${formatDate(payment.paymentDate)}</td>
                    </tr>
                `;
                tbody.append(row);
            });
            
            // Update pagination
            currentPaymentsPage = data.number || 0;
            totalPaymentsPages = data.totalPages || 1;
            updatePaymentsPagination();
            
            if (data.totalPages > 1) {
                $('#paymentsPagination').show();
            } else {
                $('#paymentsPagination').hide();
            }
        })
        .fail(function() {
            const tbody = $('#paymentsTableBody');
            tbody.empty();
            tbody.append(`
                <tr>
                    <td colspan="8" class="text-center text-red-400 py-8">
                        ${window.i18n?.sale?.loadPaymentsError || 'Lỗi khi tải danh sách giao dịch.'}
                    </td>
                </tr>
            `);
        });
}

/**
 * Update pagination controls
 */
function updatePaymentsPagination() {
    $('#paymentsCurrentPage').text(currentPaymentsPage + 1);
    $('#paymentsTotalPages').text(totalPaymentsPages);
    $('#paymentsPrevBtn').prop('disabled', currentPaymentsPage === 0);
    $('#paymentsNextBtn').prop('disabled', currentPaymentsPage >= totalPaymentsPages - 1);
}

/**
 * Search payments by orderCode
 */
function searchPayments() {
    const orderCodeInput = $('#searchOrderCode').val().trim();
    
    if (orderCodeInput === '') {
        // If empty, reset search
        resetSearch();
        return;
    }
    
    // Parse orderCode (remove commas and spaces)
    const cleanedOrderCode = orderCodeInput.replace(/,/g, '').replace(/\s/g, '');
    
    // Validate that it's a number
    const orderCode = parseInt(cleanedOrderCode);
    if (isNaN(orderCode)) {
        alert(window.i18n?.sale?.invalidOrderCode || 'Vui lòng nhập mã giao dịch hợp lệ (số)');
        return;
    }
    
    searchOrderCode = orderCode;
    currentPaymentsPage = 0; // Reset to first page when searching
    fetchPayments(0);
}

/**
 * Reset search and show all payments
 */
function resetSearch() {
    $('#searchOrderCode').val('');
    searchOrderCode = null;
    currentPaymentsPage = 0;
    fetchPayments(0);
}

// Initialize on page load
$(document).ready(function() {
    fetchSummaryStats();
    initRevenueChart();
    initPaymentCountsChart();
    
    // Load initial chart data
    fetchRevenueChartData('month');
    fetchPaymentCountsChartData('month');
    
    // Handle period change for revenue chart
    const revenuePeriodSelect = document.getElementById('revenueTimePeriod');
    if (revenuePeriodSelect) {
        revenuePeriodSelect.addEventListener('change', function() {
            fetchRevenueChartData(this.value);
        });
    }
    
    // Handle period change for payment counts chart
    const paymentCountsPeriodSelect = document.getElementById('paymentCountsTimePeriod');
    if (paymentCountsPeriodSelect) {
        paymentCountsPeriodSelect.addEventListener('change', function() {
            fetchPaymentCountsChartData(this.value);
        });
    }
    
    // Load payments list
    fetchPayments(0);
    
    // Pagination handlers
    $('#paymentsPrevBtn').on('click', function() {
        if (currentPaymentsPage > 0) {
            fetchPayments(currentPaymentsPage - 1);
        }
    });
    
    $('#paymentsNextBtn').on('click', function() {
        if (currentPaymentsPage < totalPaymentsPages - 1) {
            fetchPayments(currentPaymentsPage + 1);
        }
    });
    
    // Search button handler
    $('#searchBtn').on('click', function() {
        searchPayments();
    });
    
    // Reset search button handler
    $('#resetSearchBtn').on('click', function() {
        resetSearch();
    });
    
    // Enter key handler for search input
    $('#searchOrderCode').on('keypress', function(e) {
        if (e.key === 'Enter') {
            e.preventDefault();
            searchPayments();
        }
    });
    
    // Form validation for premium plan
    $('#planForm').on('submit', function(e) {
        const priceInput = $('#price');
        const priceValue = parseFloat(priceInput.val());
        
        // Clear previous error
        priceInput.removeClass('is-invalid');
        const errorDiv = priceInput.closest('.mb-3').find('.text-danger').not(':has(span)');
        errorDiv.text('');
        
        // Validate price
        if (isNaN(priceValue) || priceValue < 1000) {
            e.preventDefault();
            priceInput.addClass('is-invalid');
            errorDiv.text('Giá phải ít nhất 1,000 VNĐ');
            priceInput.focus();
            return false;
        }
    });
    
    // Real-time validation for price input
    $('#price').on('input', function() {
        const priceValue = parseFloat($(this).val());
        const errorDiv = $(this).closest('.mb-3').find('.text-danger').not(':has(span)');
        
        if ($(this).val() && (isNaN(priceValue) || priceValue < 1000)) {
            $(this).addClass('is-invalid');
            errorDiv.text('Giá phải ít nhất 1,000 VNĐ');
        } else {
            $(this).removeClass('is-invalid');
            errorDiv.text('');
        }
    });
});

