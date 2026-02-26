const container = document.querySelector('.container');
const registerBtn = document.querySelector('.register-btn');
const loginBtn = document.querySelector('.login-btn');
const changePassBtn = document.createElement('button');

registerBtn.addEventListener('click', () => {
    container.classList.add('active');
    container.classList.remove('active-change');
});

loginBtn.addEventListener('click', () => {
    container.classList.remove('active');
    container.classList.remove('active-change');
});

changePassBtn.addEventListener('click', () => {
    container.classList.add('active-change');
    container.classList.remove('active');
});

document.addEventListener("DOMContentLoaded", function () {
    var showRegisterForm = "${showRegisterForm}";
    if (showRegisterForm === "true") {
        document.querySelector(".form-box.register").classList.add("active");
    }
});

document.addEventListener("DOMContentLoaded", function () {
    const forgotPasswordLink = document.querySelector(".forgot-link a");
    const container = document.querySelector(".container");

    // Điều hướng sang trang Quên mật khẩu
    if (forgotPasswordLink) {
        forgotPasswordLink.addEventListener("click", function (event) {
            // Nếu link đã có href=/forgot-password, để trình duyệt điều hướng
            // Phòng trường hợp thiếu href, fallback điều hướng thủ công
            const href = forgotPasswordLink.getAttribute('href') || forgotPasswordLink.getAttribute('th:href');
            if (!href) {
                event.preventDefault();
                window.location.href = '/forgot-password';
            }
        });
    }

    // Đóng form khi nhấn ra ngoài
    // Bỏ cơ chế đóng popup vì đã chuyển sang trang riêng
});
