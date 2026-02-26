// Sale Revenue Page JavaScript

// Global variables
let revenueChart = null;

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
        $('#totalRevenue').text(formatCurrency(data.totalRevenue || 0));
        $('#premiumThisMonth').text(data.premiumThisMonth || 0);
        $('#successfulPayments').text(data.successfulPayments || 0);
        $('#failedPayments').text(data.failedPayments || 0);
        $('#pendingPayments').text(data.pendingPayments || 0);
    }).fail(function() {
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
                    ticks: { color: '#cbd5e1' },
                    grid: { color: 'rgba(255, 255, 255, 0.1)' }
                },
                x: {
                    ticks: { color: '#cbd5e1' },
                    grid: { color: 'rgba(255, 255, 255, 0.1)' }
                }
            },
            plugins: {
                legend: { labels: { color: '#cbd5e1' } }
            }
        }
    });
}


/**
 * Fetch revenue chart data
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
 * Open create plan modal
 */
function openCreateModal() {
    $('#planModalLabel').text(window.i18n?.sale?.createPlan || 'Tạo mới Premium Plan');
    $('#planForm').attr('action', '/sale/plans/create?page=' + getCurrentPage());
    $('#planId').val('');
    $('#planName').val('');
    $('#price').val('');
    $('#durationInMonths').val('');
    $('#description').val('');
    $('.text-danger').text('');
}

/**
 * Open edit plan modal
 */
async function openEditModal(planId) {
    try {
        const response = await fetch('/sale/plans/' + planId, {
            credentials: 'include'
        });
        if (!response.ok) {
            if (response.status === 403) {
                throw new Error(window.i18n?.sale?.noPermission || 'Bạn không có quyền truy cập. Vui lòng đăng nhập lại.');
            }
            throw new Error(window.i18n?.sale?.planNotFound || 'Không tìm thấy plan');
        }
        const plan = await response.json();
        
        $('#planModalLabel').text(window.i18n?.sale?.editPlan || 'Chỉnh sửa Premium Plan');
        $('#planForm').attr('action', '/sale/plans/update/' + planId + '?page=' + getCurrentPage());
        $('#planId').val(plan.planID);
        $('#planName').val(plan.planName);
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
 * Get current page from URL
 */
function getCurrentPage() {
    const urlParams = new URLSearchParams(window.location.search);
    return urlParams.get('page') || '0';
}

/**
 * Delete premium plan
 */
function deletePlan(planId) {
    if (confirm(window.i18n?.sale?.confirmDelete || 'Bạn có chắc chắn muốn xóa premium plan này?')) {
        const form = document.createElement('form');
        form.method = 'POST';
        form.action = '/sale/plans/delete/' + planId + '?page=' + getCurrentPage();
        
        const csrfInput = document.createElement('input');
        csrfInput.type = 'hidden';
        csrfInput.name = '_csrf';
        csrfInput.value = document.getElementById('csrf-token').value;
        form.appendChild(csrfInput);
        
        document.body.appendChild(form);
        form.submit();
    }
}

// Initialize on page load
$(document).ready(function() {
    fetchSummaryStats();
    initRevenueChart();
    fetchRevenueChartData('month');
    
    const revenuePeriodSelect = document.getElementById('revenueTimePeriod');
    if (revenuePeriodSelect) {
        revenuePeriodSelect.addEventListener('change', function() {
            fetchRevenueChartData(this.value);
        });
    }
    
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
