// Premium Plans Page JavaScript

// CSRF Token
const csrfToken = document.querySelector('meta[name="_csrf"]')?.getAttribute('content') || '';
const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content') || 'X-CSRF-TOKEN';

/**
 * Hiển thị thông báo alert
 * @param {string} message - Nội dung thông báo
 * @param {string} type - Loại alert: 'error' hoặc 'success'
 */
function showAlert(message, type) {
  const alertDiv = document.getElementById('alertMessage');
  if (!alertDiv) return;
  
  alertDiv.textContent = message;
  alertDiv.className = 'alert alert-' + type + ' show';
  setTimeout(() => {
    alertDiv.classList.remove('show');
  }, 5000);
}

/**
 * Xử lý mua premium plan
 * @param {number} planId - ID của plan cần mua
 */
async function purchasePlan(planId) {
  const button = document.querySelector(`button[data-plan-id="${planId}"]`);
  if (!button) return;

  // Disable button and show loading
  button.disabled = true;
  button.classList.add('loading');
  button.textContent = window.i18n?.payment?.processing || 'Đang xử lý...';

  try {
    const response = await fetch('/api/payment/create', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        [csrfHeader]: csrfToken
      },
      credentials: 'include',
      body: JSON.stringify({
        planID: planId
      })
    });

    const data = await response.json();

    if (response.ok && data.success) {
      // Redirect to PayOS checkout
      if (data.data && data.data.checkoutUrl) {
        window.location.href = data.data.checkoutUrl;
      } else {
        throw new Error(window.i18n?.payment?.noCheckoutUrl || 'Không nhận được link thanh toán');
      }
    } else {
      throw new Error(data.message || window.i18n?.payment?.errorOccurred || 'Có lỗi xảy ra khi tạo link thanh toán');
    }
  } catch (error) {
    console.error('Error:', error);
    showAlert(error.message || window.i18n?.payment?.errorOccurred || 'Có lỗi xảy ra. Vui lòng thử lại sau.', 'error');
    
    // Re-enable button
    button.disabled = false;
    button.classList.remove('loading');
    button.textContent = window.i18n?.payment?.buyNow || 'Mua ngay';
  }
}

