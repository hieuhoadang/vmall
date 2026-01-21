// Kiểm tra URL parameters để hiển thị lỗi
document.addEventListener('DOMContentLoaded', function() {
    const params = new URLSearchParams(window.location.search);
    const errorMessage = document.getElementById('error-message');

    if (params.get('error')) {
        errorMessage.textContent = "Tên đăng nhập hoặc mật khẩu không đúng";
        errorMessage.style.display = 'block';
        errorMessage.style.color = '#d32f2f';

        // Shake animation cho form khi login fail
        const form = document.querySelector('.login-form');
        form.style.animation = 'shake 0.5s';
        setTimeout(() => {
            form.style.animation = '';
        }, 500);

    } else if (params.get('logout')) {
        errorMessage.textContent = "Bạn đã đăng xuất thành công";
        errorMessage.style.color = '#4caf50';
        errorMessage.style.display = 'block';
    } else {
        errorMessage.style.display = 'none';
    }

    // Thêm loading effect khi submit form
    const form = document.querySelector('.login-form');
    const submitButton = form.querySelector('button[type="submit"]');

    form.addEventListener('submit', function(e) {
        submitButton.innerHTML = '<span class="loading">Đang đăng nhập...</span>';
        submitButton.disabled = true;
        submitButton.style.opacity = '0.7';
    });

    // Thêm focus effect cho inputs
    const inputs = document.querySelectorAll('.input-group input');
    inputs.forEach(input => {
        input.addEventListener('focus', function() {
            this.parentElement.style.transform = 'scale(1.02)';
            this.parentElement.style.transition = 'transform 0.2s ease';
        });

        input.addEventListener('blur', function() {
            this.parentElement.style.transform = 'scale(1)';
        });
    });
});

// Thêm shake animation CSS dynamically
const style = document.createElement('style');
style.textContent = `
    @keyframes shake {
        0%, 100% { transform: translateX(0); }
        10%, 30%, 50%, 70%, 90% { transform: translateX(-10px); }
        20%, 40%, 60%, 80% { transform: translateX(10px); }
    }
    
    .loading {
        display: inline-block;
        animation: pulse 1.5s ease-in-out infinite;
    }
    
    @keyframes pulse {
        0%, 100% { opacity: 1; }
        50% { opacity: 0.5; }
    }
`;
document.head.appendChild(style);