/**
 * Phân hệ Admin (admin.html) — Tách biệt hoàn toàn với Nhân viên bán hàng.
 * Chức năng: Thêm, Xóa, Sửa, Phân quyền, Khóa/Mở khóa người dùng.
 */
(function (global) {
    'use strict';

    const S = global.VStyleStore;

    function showToast(msg, isError = false) {
        const el = document.getElementById('adminToast');
        if (!el) return;
        el.textContent = msg;
        el.className = isError
            ? 'fixed bottom-5 right-5 z-50 px-4 py-3 rounded-lg shadow-lg text-sm font-medium bg-red-600 text-white'
            : 'fixed bottom-5 right-5 z-50 px-4 py-3 rounded-lg shadow-lg text-sm font-medium bg-gray-900 text-white';
        el.classList.remove('hidden');
        clearTimeout(showToast._timer);
        showToast._timer = setTimeout(() => el.classList.add('hidden'), 3000);
    }

    function loadUsers() {
        const users = S.getUsers();
        const tbody = document.getElementById('userTable');
        if (!tbody) return;

        const search = (document.getElementById('userSearchInput')?.value || '').trim().toLowerCase();
        const roleFilter = document.getElementById('userRoleFilter')?.value || 'all';

        const filtered = users.filter((u) => {
            const matchSearch =
                !search ||
                u.username.toLowerCase().includes(search) ||
                (u.fullName || '').toLowerCase().includes(search) ||
                (u.email || '').toLowerCase().includes(search);
            const matchRole = roleFilter === 'all' || String(u.role) === roleFilter;
            return matchSearch && matchRole;
        });

        updateAdminSummary(users);

        if (filtered.length === 0) {
            tbody.innerHTML = `
                <tr>
                    <td colspan="7" class="p-6 text-center text-gray-500 text-sm">Không có người dùng nào phù hợp bộ lọc.</td>
                </tr>
            `;
            return;
        }

        const currentUser = S.getCurrentUser() || {};

        tbody.innerHTML = filtered
            .map((u) => {
                let roleName = S.ROLE_LABELS[u.role] || 'Khách hàng';
                let badgeClass = 'bg-gray-100 text-gray-800';
                if (u.role === 1) badgeClass = 'bg-red-100 text-red-800 font-semibold';
                else if (u.role === 2) badgeClass = 'bg-blue-100 text-blue-800 font-semibold';

                const isActive = u.active !== false;
                const statusBadge = isActive
                    ? '<span class="px-2 py-0.5 rounded-full text-xs bg-green-100 text-green-800 font-medium">Hoạt động</span>'
                    : '<span class="px-2 py-0.5 rounded-full text-xs bg-gray-200 text-gray-600 font-medium">Đã khóa</span>';

                const isMe = currentUser.username === u.username;

                return `
                    <tr class="border-b hover:bg-gray-50 transition-colors">
                        <td class="p-3 text-sm text-gray-600 font-mono">#${u.id}</td>
                        <td class="p-3 font-semibold text-gray-900">
                            ${S.escapeHtml(u.username)}
                            ${isMe ? '<span class="ml-1 text-xs text-emerald-600 font-normal">(Bạn)</span>' : ''}
                        </td>
                        <td class="p-3 text-sm text-gray-700">${S.escapeHtml(u.fullName || '—')}</td>
                        <td class="p-3 text-xs text-gray-600">
                            <div>${S.escapeHtml(u.phone || '—')}</div>
                            <div>${S.escapeHtml(u.email || '')}</div>
                        </td>
                        <td class="p-3"><span class="px-2.5 py-1 rounded text-xs ${badgeClass}">${S.escapeHtml(roleName)}</span></td>
                        <td class="p-3">${statusBadge}</td>
                        <td class="p-3 space-x-2 whitespace-nowrap">
                            <button type="button" onclick="openEditUserModal(${u.id})"
                                class="text-blue-600 hover:text-blue-800 text-sm font-medium">
                                Sửa / Phân quyền
                            </button>
                            <button type="button" onclick="deleteUser(${u.id})"
                                ${isMe ? 'disabled title="Không thể tự xóa bản thân"' : ''}
                                class="text-red-500 hover:text-red-700 text-sm font-medium disabled:opacity-40 disabled:cursor-not-allowed">
                                Xóa
                            </button>
                        </td>
                    </tr>
                `;
            })
            .join('');
    }

    function updateAdminSummary(users) {
        const totalEl = document.getElementById('statTotalUsers');
        const adminEl = document.getElementById('statAdminCount');
        const staffEl = document.getElementById('statStaffCount');
        const customerEl = document.getElementById('statCustomerCount');
        if (totalEl) totalEl.textContent = String(users.length);
        if (adminEl) adminEl.textContent = String(users.filter((u) => u.role === 1).length);
        if (staffEl) staffEl.textContent = String(users.filter((u) => u.role === 2).length);
        if (customerEl) customerEl.textContent = String(users.filter((u) => u.role === 3).length);
    }

    function openAddUserModal() {
        const dialog = document.getElementById('userModal');
        const form = document.getElementById('userForm');
        if (!dialog || !form) return;

        form.reset();
        document.getElementById('userModalTitle').textContent = 'Thêm Người dùng mới';
        document.getElementById('userEditId').value = '';
        document.getElementById('userUsername').readOnly = false;
        document.getElementById('userUsername').classList.remove('bg-gray-100');
        document.getElementById('userPassword').placeholder = 'Mặc định: 123 (nếu để trống)';
        document.getElementById('userPassword').value = '123';
        document.getElementById('userRole').value = '2';
        document.getElementById('userActive').checked = true;
        dialog.showModal();
    }

    function openEditUserModal(userId) {
        const user = S.getUsers().find((u) => u.id === Number(userId));
        const dialog = document.getElementById('userModal');
        if (!user || !dialog) return;

        document.getElementById('userModalTitle').textContent = `Sửa & Phân quyền: ${user.username}`;
        document.getElementById('userEditId').value = String(user.id);
        document.getElementById('userUsername').value = user.username;
        document.getElementById('userUsername').readOnly = false;
        document.getElementById('userUsername').classList.remove('bg-gray-100');
        document.getElementById('userFullName').value = user.fullName || '';
        document.getElementById('userPhone').value = user.phone || '';
        document.getElementById('userEmail').value = user.email || '';
        document.getElementById('userPassword').value = '';
        document.getElementById('userPassword').placeholder = 'Để trống nếu giữ nguyên mật khẩu cũ';
        document.getElementById('userRole').value = String(user.role);
        document.getElementById('userActive').checked = user.active !== false;
        dialog.showModal();
    }

    function saveUserForm(event) {
        event.preventDefault();
        const editId = document.getElementById('userEditId').value;
        const isEdit = Boolean(editId);

        const res = S.upsertUser(
            {
                id: editId ? Number(editId) : null,
                username: document.getElementById('userUsername').value,
                password: document.getElementById('userPassword').value,
                fullName: document.getElementById('userFullName').value,
                phone: document.getElementById('userPhone').value,
                email: document.getElementById('userEmail').value,
                role: document.getElementById('userRole').value,
                active: document.getElementById('userActive').checked
            },
            isEdit
        );

        if (!res.ok) {
            showToast(res.error, true);
            return;
        }

        document.getElementById('userModal')?.close();
        loadUsers();
        showToast(isEdit ? 'Đã cập nhật thông tin & phân quyền user!' : 'Đã thêm tài khoản mới thành công!');
    }

    function deleteUser(userId) {
        const user = S.getUsers().find((u) => u.id === Number(userId));
        if (!user) return;
        if (!confirm(`Bạn có chắc muốn xóa tài khoản "${user.username}"?`)) return;

        const res = S.deleteUserById(userId);
        if (!res.ok) {
            showToast(res.error, true);
            return;
        }
        loadUsers();
        showToast(`Đã xóa tài khoản "${user.username}".`);
    }

    document.addEventListener('DOMContentLoaded', () => {
        document.getElementById('userSearchInput')?.addEventListener('input', loadUsers);
        document.getElementById('userRoleFilter')?.addEventListener('change', loadUsers);
        document.getElementById('userForm')?.addEventListener('submit', saveUserForm);
        loadUsers();
    });

    global.openAddUserModal = openAddUserModal;
    global.openEditUserModal = openEditUserModal;
    global.deleteUser = deleteUser;
})(window);
