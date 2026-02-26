// Sale Registrations Page JavaScript

// Global variables
let paymentCountsChart = null;
let currentPaymentsPage = 0;
let paymentsPageSize = 5;
let totalPaymentsPages = 1;
let searchOrderCode = null;

/**
 * Format currency to Vietnamese Dong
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
        $('#premiumThisMonth').text(data.premiumThisMonth || 0);
    }).fail(function() {
        $('#totalUsers').text('Error');
        $('#premiumThisMonth').text('Error');
    });
}

/**
 * Initialize payment counts chart
 */
function initPaymentCountsChart() {
    const paymentCountsCtx = document.getElementById('paymentCountsChart');
    if (!paymentCountsCtx) return;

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
                    ticks: { color: '#cbd5e1', stepSize: 1 },
                    grid: { color: 'rgba(255, 255, 255, 0.1)' }
                },
                x: {
                    stacked: false,
                    ticks: { color: '#cbd5e1' },
                    grid: { color: 'rgba(255, 255, 255, 0.1)' }
                }
            },
            plugins: {
                legend: { labels: { color: '#cbd5e1' } },
                tooltip: { mode: 'index', intersect: false }
            }
        }
    });
}


/**
 * Fetch payment counts chart data
 */
async function fetchPaymentCountsChartData(period) {
    if (!paymentCountsChart) return;

    const validPeriod = period || 'month';
    const url = '/api/admin/payment-counts?period=' + validPeriod + '&t=' + Date.now();
    
    try {
        const response = await fetch(url, { cache: 'no-store' });
        if (!response.ok) throw new Error('API Error');
        
        const data = await response.json();
        
        if (!data || data.length === 0) {
            paymentCountsChart.data.labels = [window.i18n?.sale?.noData || 'Không có dữ liệu'];
            paymentCountsChart.data.datasets[0].data = [0];
            paymentCountsChart.data.datasets[1].data = [0];
            paymentCountsChart.data.datasets[2].data = [0];
            paymentCountsChart.update();
            return;
        }
        
        const labels = data.map(item => item.period || 'Undefined');
        const successful = data.map(item => item.successful || 0);
        const pending = data.map(item => item.pending || 0);
        const failed = data.map(item => item.failed || 0);
        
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
        resetSearch();
        return;
    }
    
    const cleanedOrderCode = orderCodeInput.replace(/,/g, '').replace(/\s/g, '');
    const orderCode = parseInt(cleanedOrderCode);
    if (isNaN(orderCode)) {
        alert(window.i18n?.sale?.invalidOrderCode || 'Vui lòng nhập mã giao dịch hợp lệ (số)');
        return;
    }
    
    searchOrderCode = orderCode;
    currentPaymentsPage = 0;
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
    initPaymentCountsChart();
    fetchPaymentCountsChartData('month');
    
    const paymentCountsPeriodSelect = document.getElementById('paymentCountsTimePeriod');
    if (paymentCountsPeriodSelect) {
        paymentCountsPeriodSelect.addEventListener('change', function() {
            fetchPaymentCountsChartData(this.value);
        });
    }
    
    fetchPayments(0);
    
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
    
    $('#searchBtn').on('click', function() {
        searchPayments();
    });
    
    $('#resetSearchBtn').on('click', function() {
        resetSearch();
    });
    
    $('#searchOrderCode').on('keypress', function(e) {
        if (e.key === 'Enter') {
            e.preventDefault();
            searchPayments();
        }
    });
});
