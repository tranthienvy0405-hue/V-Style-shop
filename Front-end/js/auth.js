// Khởi tạo Data mẫu
if (!localStorage.getItem('db_users')) {
    localStorage.setItem('db_users', JSON.stringify([
        { username: 'admin', password: '123', role: 1 }, 
        { username: 'staff', password: '123', role: 2 }, 
        { username: 'khachhang', password: '123', role: 3 } 
    ]));
}

function checkSecurity() {
    const user = JSON.parse(localStorage.getItem('currentUser'));
    const currentPath = window.location.pathname;

    // QUY TẮC MỚI: Nếu CHƯA đăng nhập
    if (!user) {
        // Chỉ chặn nếu cố tình vào trang của Nhân viên hoặc Admin
        if (currentPath.includes('admin.html') || currentPath.includes('staff.html')) {
            alert('Vui lòng đăng nhập để truy cập trang quản lý!');
            window.location.href = 'login.html';
        }
        // Trái lại, nếu ở index.html hoặc login.html thì cho phép xem bình thường
        return; 
    }

    // QUY TẮC: Nếu ĐÃ đăng nhập
    if (user) {
        // Nếu đã login mà quay lại trang login -> Đá về đúng không gian làm việc
        if (currentPath.includes('login.html')) {
            redirectByRole(user.role);
        } else if (currentPath.includes('admin.html') && user.role !== 1) {
            alert('Bạn không có quyền vào trang Admin!');
            redirectByRole(user.role);
        } else if (currentPath.includes('staff.html') && user.role !== 2) {
            alert('Bạn không có quyền vào trang Nhân viên!');
            redirectByRole(user.role);
        }
    }
}

function redirectByRole(role) {
    if (role === 1) window.location.href = 'admin.html';
    else if (role === 2) window.location.href = 'staff.html';
    else window.location.href = 'index.html'; // Khách hàng thì ở lại trang chủ
}

function logout() {
    localStorage.removeItem('currentUser');
    window.location.href = 'index.html'; // Đăng xuất xong cho về trang chủ
}

// Xử lý nút Đăng nhập được gọi qua onclick="handleLogin()" ở giao diện
function handleLogin() {
    const u = document.getElementById('username').value;
    const p = document.getElementById('password').value;
    const users = JSON.parse(localStorage.getItem('db_users')) || [];
    
    const found = users.find(user => user.username === u && user.password === p);
    if (found) {
        localStorage.setItem('currentUser', JSON.stringify(found));
        redirectByRole(found.role);
    } else {
        alert('Sai tài khoản hoặc mật khẩu!');
    }
}

// Gắn sự kiện đăng xuất cho các thẻ <a> chứa chữ "Đăng xuất"
document.addEventListener('DOMContentLoaded', () => {
    const logoutLinks = document.querySelectorAll('a[href="login.html"]');
    logoutLinks.forEach(link => {
        if(link.textContent.toLowerCase().includes('đăng xuất')) {
            link.onclick = (e) => {
                e.preventDefault();
                logout();
            };
        }
    });
});

// Luôn chạy hàm bảo vệ khi mở bất kỳ trang nào
checkSecurity();
