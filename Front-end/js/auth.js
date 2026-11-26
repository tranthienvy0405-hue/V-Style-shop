/**
 * Xử lý đăng nhập, đăng ký khách hàng, phân quyền trang và đăng xuất.
 */
(function (global) {
    'use strict';

    function redirectByRole(role) {
        if (role === 1) global.location.href = 'admin.html';
        else if (role === 2) global.location.href = 'staff.html';
        else global.location.href = 'index.html';
    }

    function showAuthMessage(msg, isSuccess = false) {
        const box = document.getElementById('authMessage');
        if (!box) {
            alert(msg);
            return;
        }
        box.textContent = msg;
        box.className = isSuccess
            ? 'mb-4 p-3 rounded text-sm bg-green-50 text-green-700 border border-green-200'
            : 'mb-4 p-3 rounded text-sm bg-red-50 text-red-700 border border-red-200';
        box.classList.remove('hidden');
    }

    function checkSecurity() {
        const user = global.VStyleStore.getCurrentUser();
        const currentPath = global.location.pathname.toLowerCase();

        if (!user) {
            if (currentPath.endsWith('/admin.html') || currentPath.endsWith('\\admin.html') || currentPath.includes('admin.html') ||
                currentPath.endsWith('/staff.html') || currentPath.endsWith('\\staff.html') || currentPath.includes('staff.html')) {
                alert('Vui lòng đăng nhập để truy cập trang quản lý!');
                global.location.href = 'login.html';
            }
            return;
        }

        if (currentPath.includes('login.html')) {
            redirectByRole(user.role);
        } else if (currentPath.includes('admin.html') && user.role !== 1) {
            alert('Bạn không có quyền vào trang Admin!');
            redirectByRole(user.role);
        } else if (currentPath.includes('staff.html') && user.role !== 2) {
            alert('Bạn không có quyền vào trang Nhân viên bán hàng!');
            redirectByRole(user.role);
        }
    }

    function logout() {
        global.VStyleStore.setCurrentUser(null);
        global.location.href = 'index.html';
    }

    function handleLogin(event) {
        if (event) event.preventDefault();
        const uEl = document.getElementById('username');
        const pEl = document.getElementById('password');
        if (!uEl || !pEl) return;

        const res = global.VStyleStore.authenticate(uEl.value, pEl.value);
        if (!res.ok) {
            showAuthMessage(res.error, false);
            return;
        }
        redirectByRole(res.user.role);
    }

    function handleRegister(event) {
        if (event) event.preventDefault();
        const res = global.VStyleStore.registerCustomer({
            username: document.getElementById('regUsername')?.value,
            password: document.getElementById('regPassword')?.value,
            fullName: document.getElementById('regFullName')?.value,
            phone: document.getElementById('regPhone')?.value,
            email: document.getElementById('regEmail')?.value,
            address: document.getElementById('regAddress')?.value
        });
        if (!res.ok) {
            showAuthMessage(res.error, false);
            return;
        }
        redirectByRole(res.user.role);
    }

    function switchAuthTab(mode) {
        const loginForm = document.getElementById('loginForm');
        const registerForm = document.getElementById('registerForm');
        const tabLogin = document.getElementById('tabLoginBtn');
        const tabRegister = document.getElementById('tabRegisterBtn');
        const msgBox = document.getElementById('authMessage');
        if (msgBox) msgBox.classList.add('hidden');

        if (!loginForm || !registerForm) return;
        const isLogin = mode === 'login';
        loginForm.classList.toggle('hidden', !isLogin);
        registerForm.classList.toggle('hidden', isLogin);

        if (tabLogin && tabRegister) {
            tabLogin.className = isLogin
                ? 'flex-1 py-2 font-semibold border-b-2 border-black text-black'
                : 'flex-1 py-2 font-medium text-gray-500 hover:text-black border-b border-gray-200';
            tabRegister.className = !isLogin
                ? 'flex-1 py-2 font-semibold border-b-2 border-black text-black'
                : 'flex-1 py-2 font-medium text-gray-500 hover:text-black border-b border-gray-200';
        }
    }

    function fillDemoAccount(username, password) {
        switchAuthTab('login');
        const uEl = document.getElementById('username');
        const pEl = document.getElementById('password');
        if (uEl) uEl.value = username;
        if (pEl) pEl.value = password;
    }

    function renderSessionWidgets() {
        const user = global.VStyleStore.getCurrentUser();
        const badge = document.getElementById('currentUserBadge');
        if (badge && user) {
            badge.textContent = `${user.fullName || user.username} (${global.VStyleStore.ROLE_LABELS[user.role] || 'User'})`;
        }

        const logoutLinks = document.querySelectorAll('a[data-logout="true"], a[href="login.html"]');
        logoutLinks.forEach((link) => {
            if (link.dataset.logout === 'true' || link.textContent.toLowerCase().includes('đăng xuất')) {
                link.addEventListener('click', (e) => {
                    e.preventDefault();
                    logout();
                });
            }
        });
    }

    document.addEventListener('DOMContentLoaded', renderSessionWidgets);

    global.handleLogin = handleLogin;
    global.handleRegister = handleRegister;
    global.switchAuthTab = switchAuthTab;
    global.fillDemoAccount = fillDemoAccount;
    global.logout = logout;

    checkSecurity();
})(window);
