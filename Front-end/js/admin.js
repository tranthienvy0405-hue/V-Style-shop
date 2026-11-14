// Render bảng danh sách người dùng với giao diện Tailwind CSS
function loadUsers() {
    const users = JSON.parse(localStorage.getItem('db_users')) || [];
    const tbody = document.getElementById('userTable');
    if (!tbody) return;

    tbody.innerHTML = '';
    
    users.forEach((u, index) => {
        // Gắn nhãn màu cho quyền theo Tailwind
        let roleName = 'Khách Hàng';
        let badgeClass = 'bg-gray-200 text-gray-800';
        
        if (u.role === 1) { roleName = 'Admin'; badgeClass = 'bg-red-100 text-red-800 font-semibold'; }
        if (u.role === 2) { roleName = 'Nhân Viên'; badgeClass = 'bg-blue-100 text-blue-800 font-semibold'; }

        // Kiểm tra xem đây có phải tài khoản đang đăng nhập không
        const currentUser = JSON.parse(localStorage.getItem('currentUser')) || {};
        let isMe = (currentUser.username === u.username);

        tbody.innerHTML += `
            <tr class="border-b hover:bg-gray-50 transition-colors">
                <td class="p-3 text-center">${index + 1}</td>
                <td class="p-3 font-bold">${u.username}</td>
                <td class="p-3"><span class="px-2 py-1 rounded text-sm ${badgeClass}">${roleName}</span></td>
                <td class="p-3">
                    <button class="text-red-500 hover:text-red-700 font-medium cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed" 
                        onclick="deleteUser('${u.username}')" 
                        ${isMe ? 'disabled title="Không thể tự xóa bản thân"' : ''}>
                        Xóa
                    </button>
                </td>
            </tr>
        `;
    });
}

// Thêm người dùng mới
function addUser() {
    let name = prompt("Nhập tên đăng nhập mới:");
    if (!name) return; // Hủy thao tác nếu không nhập

    let roleStr = prompt("Nhập số Quyền (1: Admin, 2: Nhân viên, 3: Khách hàng):", "2");
    if (!roleStr) return;

    let users = JSON.parse(localStorage.getItem('db_users')) || [];
    
    // Kiểm tra trùng lặp
    if (users.find(u => u.username === name)) {
        alert("Tên đăng nhập này đã tồn tại!");
        return;
    }

    // Thêm vào danh sách
    users.push({ username: name, password: '123', role: parseInt(roleStr) });
    localStorage.setItem('db_users', JSON.stringify(users));
    
    alert(`Đã thêm tài khoản "${name}" với mật khẩu mặc định là "123"!`);
    loadUsers();
}

// Xóa người dùng
function deleteUser(username) {
    if(confirm(`Bạn có chắc muốn xóa tài khoản "${username}"?`)) {
        let users = JSON.parse(localStorage.getItem('db_users'));
        users = users.filter(u => u.username !== username);
        
        localStorage.setItem('db_users', JSON.stringify(users));
        loadUsers();
    }
}

// Gắn sự kiện và chạy hàm khi load trang
document.addEventListener('DOMContentLoaded', () => {
    // Tìm nút Thêm User trong HTML và gắn sự kiện
    const btnAdd = document.querySelector('button.bg-blue-600');
    if(btnAdd && !btnAdd.hasAttribute('onclick')) {
        btnAdd.setAttribute('onclick', 'addUser()');
    }
    loadUsers();
});
