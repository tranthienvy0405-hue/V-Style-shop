/**
 * VStyleStore — Lớp dữ liệu và nghiệp vụ dùng chung cho Front-end (localStorage mock).
 * Thiết kế tách riêng để sau này thay bằng fetch() tới Backend REST API dễ dàng.
 */
(function (global) {
    'use strict';

    const KEYS = {
        USERS: 'vstyle_users_v1',
        PRODUCTS: 'vstyle_products_v1',
        ORDERS: 'vstyle_orders_v1',
        INVOICES: 'vstyle_invoices_v1',
        CART: 'vstyle_cart_v1',
        SESSION: 'vstyle_current_user_v1'
    };

    const ROLE_LABELS = {
        1: 'Admin',
        2: 'Nhân viên bán hàng',
        3: 'Khách hàng'
    };

    const ORDER_STATUS = {
        PENDING: 'Chờ duyệt',
        APPROVED: 'Đã duyệt',
        CANCELLED: 'Đã hủy'
    };

    const FALLBACK_IMG =
        'data:image/svg+xml;utf8,' +
        encodeURIComponent(
            '<svg xmlns="http://www.w3.org/2000/svg" width="400" height="300" viewBox="0 0 400 300">' +
            '<rect width="400" height="300" fill="#e5e7eb"/>' +
            '<text x="50%" y="50%" dominant-baseline="middle" text-anchor="middle" fill="#6b7280" font-family="sans-serif" font-size="18">V-Style Fashion</text>' +
            '</svg>'
        );

    const DEFAULT_USERS = [
        {
            id: 1,
            username: 'admin',
            password: '123',
            fullName: 'Quản trị viên Hệ thống',
            phone: '0901000001',
            email: 'admin@vstyle.vn',
            role: 1,
            active: true
        },
        {
            id: 2,
            username: 'staff',
            password: '123',
            fullName: 'Nguyễn Minh Quân (NV Bán hàng)',
            phone: '0902000002',
            email: 'staff@vstyle.vn',
            role: 2,
            active: true
        },
        {
            id: 3,
            username: 'khachhang',
            password: '123',
            fullName: 'Nguyễn Văn A',
            phone: '0903123456',
            email: 'khachhang@gmail.com',
            address: '273 An Dương Vương, Q.5, TP.HCM',
            role: 3,
            active: true
        }
    ];

    const DEFAULT_PRODUCTS = [
        {
            id: 1,
            code: 'SP01',
            name: 'Áo Thun Cổ Tròn Basic',
            category: 'Áo thun',
            price: 250000,
            img: 'https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?w=500',
            description: 'Chất liệu cotton 100% co giãn 4 chiều, thoáng mát phù hợp mặc hằng ngày.',
            active: true,
            variants: [
                { size: 'M', color: 'Trắng', stock: 8 },
                { size: 'L', color: 'Đen', stock: 6 }
            ]
        },
        {
            id: 2,
            code: 'SP02',
            name: 'Quần Jean Ống Suông',
            category: 'Quần jean',
            price: 450000,
            img: 'https://images.unsplash.com/photo-1542272604-787c3835535d?w=500',
            description: 'Denim dày dặn giữ form chuẩn, phong cách trẻ trung dễ phối đồ.',
            active: true,
            variants: [
                { size: 'M', color: 'Xanh đậm', stock: 5 },
                { size: 'L', color: 'Xanh nhạt', stock: 4 }
            ]
        },
        {
            id: 3,
            code: 'SP03',
            name: 'Áo Sơ Mi Nam Tay Dài',
            category: 'Áo sơ mi',
            price: 350000,
            img: 'https://images.unsplash.com/photo-1596755094514-f87e32f85e2c?w=500',
            description: 'Vải kate lụa ít nhăn, đường may tỉ mỉ thích hợp đi làm và đi học.',
            active: true,
            variants: [
                { size: 'M', color: 'Trắng', stock: 10 },
                { size: 'XL', color: 'Xanh dương', stock: 7 }
            ]
        },
        {
            id: 4,
            code: 'SP04',
            name: 'Áo Khoác Bomber',
            category: 'Áo khoác',
            price: 550000,
            img: 'https://images.unsplash.com/photo-1591047139829-d91aecb6caea?w=500',
            description: 'Áo khoác 2 lớp chống gió nhẹ, bo tay chắc chắn.',
            active: true,
            variants: [
                { size: 'L', color: 'Đen', stock: 6 },
                { size: 'XL', color: 'Rêu', stock: 5 }
            ]
        }
    ];

    function daysAgoIso(days, hour = 10) {
        const d = new Date();
        d.setDate(d.getDate() - days);
        d.setHours(hour, 15, 0, 0);
        return d.toISOString();
    }

    const DEFAULT_ORDERS = [
        {
            orderId: 101,
            orderCode: 'DH-0101',
            username: 'khachhang',
            customerName: 'Nguyễn Văn A',
            customerPhone: '0903123456',
            customerAddress: '273 An Dương Vương, Q.5, TP.HCM',
            paymentMethod: 'Tiền mặt (COD)',
            note: 'Giao giờ hành chính',
            status: ORDER_STATUS.PENDING,
            createdAt: daysAgoIso(0, 9),
            items: [
                {
                    productId: 1,
                    productCode: 'SP01',
                    productName: 'Áo Thun Cổ Tròn Basic',
                    size: 'M',
                    color: 'Trắng',
                    qty: 2,
                    price: 250000
                }
            ],
            totalAmount: 500000
        },
        {
            orderId: 102,
            orderCode: 'DH-0102',
            username: 'khachhang',
            customerName: 'Trần Thị B',
            customerPhone: '0912345678',
            customerAddress: '105 Bà Huyện Thanh Quan, Q.3, TP.HCM',
            paymentMethod: 'Chuyển khoản',
            note: '',
            status: ORDER_STATUS.APPROVED,
            createdAt: daysAgoIso(1, 14),
            approvedAt: daysAgoIso(1, 15),
            approvedBy: 'staff',
            items: [
                {
                    productId: 2,
                    productCode: 'SP02',
                    productName: 'Quần Jean Ống Suông',
                    size: 'M',
                    color: 'Xanh đậm',
                    qty: 1,
                    price: 450000
                },
                {
                    productId: 3,
                    productCode: 'SP03',
                    productName: 'Áo Sơ Mi Nam Tay Dài',
                    size: 'M',
                    color: 'Trắng',
                    qty: 1,
                    price: 350000
                }
            ],
            totalAmount: 800000
        },
        {
            orderId: 103,
            orderCode: 'DH-0103',
            username: 'khachhang',
            customerName: 'Lê Minh C',
            customerPhone: '0988777666',
            customerAddress: '45 Nguyễn Huệ, Q.1, TP.HCM',
            paymentMethod: 'Tiền mặt (COD)',
            note: 'Đổi ý mua mẫu khác',
            status: ORDER_STATUS.CANCELLED,
            createdAt: daysAgoIso(3, 11),
            cancelledAt: daysAgoIso(3, 12),
            cancelledBy: 'staff',
            items: [
                {
                    productId: 4,
                    productCode: 'SP04',
                    productName: 'Áo Khoác Bomber',
                    size: 'L',
                    color: 'Đen',
                    qty: 1,
                    price: 550000
                }
            ],
            totalAmount: 550000
        }
    ];

    const DEFAULT_INVOICES = [
        {
            invoiceId: 1002,
            invoiceCode: 'HD-0102',
            orderId: 102,
            orderCode: 'DH-0102',
            customerName: 'Trần Thị B',
            customerPhone: '0912345678',
            customerAddress: '105 Bà Huyện Thanh Quan, Q.3, TP.HCM',
            paymentMethod: 'Chuyển khoản',
            staffUsername: 'staff',
            staffName: 'Nguyễn Minh Quân (NV Bán hàng)',
            createdAt: daysAgoIso(1, 15),
            status: 'Hợp lệ',
            items: [
                {
                    productId: 2,
                    productCode: 'SP02',
                    productName: 'Quần Jean Ống Suông',
                    size: 'M',
                    color: 'Xanh đậm',
                    qty: 1,
                    price: 450000
                },
                {
                    productId: 3,
                    productCode: 'SP03',
                    productName: 'Áo Sơ Mi Nam Tay Dài',
                    size: 'M',
                    color: 'Trắng',
                    qty: 1,
                    price: 350000
                }
            ],
            totalAmount: 800000
        }
    ];

    function clone(val) {
        return typeof structuredClone === 'function'
            ? structuredClone(val)
            : JSON.parse(JSON.stringify(val));
    }

    function readJson(key, fallback) {
        try {
            const raw = localStorage.getItem(key);
            if (!raw) return null;
            return JSON.parse(raw);
        } catch {
            return fallback;
        }
    }

    function writeJson(key, value) {
        localStorage.setItem(key, JSON.stringify(value));
    }

    function initSeedData() {
        if (!readJson(KEYS.USERS, null)) {
            writeJson(KEYS.USERS, clone(DEFAULT_USERS));
        }
        if (!readJson(KEYS.PRODUCTS, null)) {
            writeJson(KEYS.PRODUCTS, clone(DEFAULT_PRODUCTS));
        }
        if (!readJson(KEYS.ORDERS, null)) {
            writeJson(KEYS.ORDERS, clone(DEFAULT_ORDERS));
        }
        if (!readJson(KEYS.INVOICES, null)) {
            writeJson(KEYS.INVOICES, clone(DEFAULT_INVOICES));
        }
        if (!readJson(KEYS.CART, null)) {
            writeJson(KEYS.CART, []);
        }
    }

    function resetDemoData() {
        writeJson(KEYS.USERS, clone(DEFAULT_USERS));
        writeJson(KEYS.PRODUCTS, clone(DEFAULT_PRODUCTS));
        writeJson(KEYS.ORDERS, clone(DEFAULT_ORDERS));
        writeJson(KEYS.INVOICES, clone(DEFAULT_INVOICES));
        writeJson(KEYS.CART, []);
    }

    function escapeHtml(str) {
        return String(str ?? '')
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function formatCurrency(amount) {
        const n = Number(amount) || 0;
        return n.toLocaleString('vi-VN') + 'đ';
    }

    function formatDateTime(iso) {
        if (!iso) return '—';
        const d = new Date(iso);
        if (Number.isNaN(d.getTime())) return '—';
        return d.toLocaleString('vi-VN', {
            year: 'numeric',
            month: '2-digit',
            day: '2-digit',
            hour: '2-digit',
            minute: '2-digit'
        });
    }

    function toDateInputValue(dateObj) {
        const d = dateObj instanceof Date ? dateObj : new Date(dateObj);
        const y = d.getFullYear();
        const m = String(d.getMonth() + 1).padStart(2, '0');
        const day = String(d.getDate()).padStart(2, '0');
        return `${y}-${m}-${day}`;
    }

    function isWithinDateRange(iso, fromDateStr, toDateStr) {
        if (!iso) return false;
        const ts = new Date(iso).getTime();
        if (Number.isNaN(ts)) return false;

        if (fromDateStr) {
            const fromTs = new Date(fromDateStr + 'T00:00:00').getTime();
            if (ts < fromTs) return false;
        }
        if (toDateStr) {
            const toTs = new Date(toDateStr + 'T23:59:59.999').getTime();
            if (ts > toTs) return false;
        }
        return true;
    }

    // --- Users & Session ---
    function getUsers() {
        initSeedData();
        return readJson(KEYS.USERS, []);
    }

    function saveUsers(users) {
        writeJson(KEYS.USERS, users);
    }

    function getCurrentUser() {
        return readJson(KEYS.SESSION, null);
    }

    function setCurrentUser(user) {
        if (!user) {
            localStorage.removeItem(KEYS.SESSION);
            return;
        }
        // Không lưu password vào session đang đăng nhập
        const safeUser = {
            id: user.id,
            username: user.username,
            fullName: user.fullName || user.username,
            phone: user.phone || '',
            email: user.email || '',
            address: user.address || '',
            role: user.role
        };
        writeJson(KEYS.SESSION, safeUser);
    }

    function authenticate(username, password) {
        const u = String(username || '').trim();
        const p = String(password || '');
        const user = getUsers().find((item) => item.username === u && item.password === p);
        if (!user) {
            return { ok: false, error: 'Sai tên đăng nhập hoặc mật khẩu!' };
        }
        if (user.active === false) {
            return { ok: false, error: 'Tài khoản này đang bị khóa. Vui lòng liên hệ Admin!' };
        }
        setCurrentUser(user);
        return { ok: true, user: getCurrentUser() };
    }

    function registerCustomer({ username, password, fullName, phone, email, address }) {
        const u = String(username || '').trim();
        const p = String(password || '');
        if (!u || u.length < 3) {
            return { ok: false, error: 'Tên đăng nhập phải có ít nhất 3 ký tự.' };
        }
        if (/\s/.test(u)) {
            return { ok: false, error: 'Tên đăng nhập không được chứa khoảng trắng.' };
        }
        if (!p || p.length < 3) {
            return { ok: false, error: 'Mật khẩu phải có ít nhất 3 ký tự.' };
        }
        const users = getUsers();
        if (users.some((item) => item.username.toLowerCase() === u.toLowerCase())) {
            return { ok: false, error: 'Tên đăng nhập này đã tồn tại!' };
        }
        const nextId = users.reduce((max, item) => Math.max(max, Number(item.id) || 0), 0) + 1;
        const newUser = {
            id: nextId,
            username: u,
            password: p,
            fullName: String(fullName || u).trim(),
            phone: String(phone || '').trim(),
            email: String(email || '').trim(),
            address: String(address || '').trim(),
            role: 3, // Luôn mặc định Khách hàng khi tự đăng ký
            active: true
        };
        users.push(newUser);
        saveUsers(users);
        setCurrentUser(newUser);
        return { ok: true, user: getCurrentUser() };
    }

    function upsertUser(payload, isEdit) {
        const users = getUsers();
        const current = getCurrentUser();
        const username = String(payload.username || '').trim();
        const role = parseInt(payload.role, 10);
        const active = payload.active !== false;

        if (!username) {
            return { ok: false, error: 'Tên đăng nhập không được để trống.' };
        }
        if (![1, 2, 3].includes(role)) {
            return { ok: false, error: 'Quyền (Role) không hợp lệ.' };
        }

        if (!isEdit) {
            if (users.some((u) => u.username.toLowerCase() === username.toLowerCase())) {
                return { ok: false, error: `Tên đăng nhập "${username}" đã tồn tại!` };
            }
            const password = String(payload.password || '123');
            if (password.length < 3) {
                return { ok: false, error: 'Mật khẩu tối thiểu 3 ký tự.' };
            }
            const nextId = users.reduce((max, u) => Math.max(max, Number(u.id) || 0), 0) + 1;
            users.push({
                id: nextId,
                username,
                password,
                fullName: String(payload.fullName || username).trim(),
                phone: String(payload.phone || '').trim(),
                email: String(payload.email || '').trim(),
                address: String(payload.address || '').trim(),
                role,
                active
            });
            saveUsers(users);
            return { ok: true };
        }

        const idx = users.findIndex((u) => u.id === Number(payload.id));
        if (idx === -1) {
            return { ok: false, error: 'Không tìm thấy người dùng để cập nhật.' };
        }

        const target = users[idx];
        const isMe = current && current.username === target.username;
        if (isMe && (role !== 1 || !active)) {
            return { ok: false, error: 'Không thể tự hạ quyền hoặc tự khóa tài khoản Admin đang đăng nhập.' };
        }

        // Bảo vệ phải còn ít nhất 1 Admin đang hoạt động
        const otherActiveAdmins = users.filter(
            (u) => u.id !== target.id && u.role === 1 && u.active !== false
        );
        if (target.role === 1 && (role !== 1 || !active) && otherActiveAdmins.length === 0) {
            return { ok: false, error: 'Hệ thống phải còn ít nhất 1 tài khoản Admin đang hoạt động.' };
        }

        const duplicateUsername = users.some(
            (u) => u.id !== target.id && u.username.toLowerCase() === username.toLowerCase()
        );
        if (duplicateUsername) {
            return { ok: false, error: `Tên đăng nhập "${username}" bị trùng.` };
        }

        users[idx] = {
            ...target,
            username,
            password: payload.password ? String(payload.password) : target.password,
            fullName: String(payload.fullName || username).trim(),
            phone: String(payload.phone || '').trim(),
            email: String(payload.email || '').trim(),
            address: String(payload.address || '').trim(),
            role,
            active
        };
        saveUsers(users);
        if (isMe) {
            setCurrentUser(users[idx]);
        }
        return { ok: true };
    }

    function deleteUserById(userId) {
        const users = getUsers();
        const current = getCurrentUser();
        const target = users.find((u) => u.id === Number(userId));
        if (!target) return { ok: false, error: 'Không tìm thấy người dùng.' };
        if (current && current.username === target.username) {
            return { ok: false, error: 'Không thể tự xóa tài khoản đang đăng nhập.' };
        }
        if (target.role === 1) {
            const otherAdmins = users.filter((u) => u.id !== target.id && u.role === 1 && u.active !== false);
            if (otherAdmins.length === 0) {
                return { ok: false, error: 'Không thể xóa tài khoản Admin duy nhất còn lại.' };
            }
        }
        saveUsers(users.filter((u) => u.id !== target.id));
        return { ok: true };
    }

    // --- Products & Stock ---
    function getProducts() {
        initSeedData();
        return readJson(KEYS.PRODUCTS, []);
    }

    function saveProducts(products) {
        writeJson(KEYS.PRODUCTS, products);
    }

    function getProductTotalStock(product) {
        if (!product || !Array.isArray(product.variants)) return 0;
        return product.variants.reduce((sum, v) => sum + Math.max(0, Number(v.stock) || 0), 0);
    }

    function findVariant(product, size, color) {
        if (!product || !Array.isArray(product.variants)) return null;
        return product.variants.find((v) => v.size === size && v.color === color) || null;
    }

    function upsertProduct(payload, isEdit) {
        const products = getProducts();
        const name = String(payload.name || '').trim();
        const category = String(payload.category || '').trim() || 'Khác';
        const price = Number(payload.price);
        const variants = Array.isArray(payload.variants) ? payload.variants : [];

        if (!name) return { ok: false, error: 'Tên sản phẩm không được để trống.' };
        if (!Number.isFinite(price) || price <= 0) {
            return { ok: false, error: 'Giá bán phải là số lớn hơn 0.' };
        }
        if (variants.length === 0) {
            return { ok: false, error: 'Sản phẩm phải có ít nhất 1 biến thể (Size / Màu / Số lượng).' };
        }

        const cleanVariants = [];
        const seen = new Set();
        for (const v of variants) {
            const size = String(v.size || '').trim();
            const color = String(v.color || '').trim();
            const stock = parseInt(v.stock, 10);
            if (!size || !color) {
                return { ok: false, error: 'Size và Màu sắc của từng biến thể không được để trống.' };
            }
            if (!Number.isFinite(stock) || stock < 0) {
                return { ok: false, error: 'Số lượng tồn kho phải >= 0.' };
            }
            const key = `${size.toLowerCase()}__${color.toLowerCase()}`;
            if (seen.has(key)) {
                return { ok: false, error: `Bị trùng biến thể Size "${size}" - Màu "${color}".` };
            }
            seen.add(key);
            cleanVariants.push({ size, color, stock });
        }

        if (!isEdit) {
            const nextId = products.reduce((max, p) => Math.max(max, Number(p.id) || 0), 0) + 1;
            const code = String(payload.code || `SP${String(nextId).padStart(2, '0')}`).trim().toUpperCase();
            if (products.some((p) => p.code.toLowerCase() === code.toLowerCase())) {
                return { ok: false, error: `Mã sản phẩm "${code}" đã tồn tại.` };
            }
            products.push({
                id: nextId,
                code,
                name,
                category,
                price,
                img: String(payload.img || '').trim() || FALLBACK_IMG,
                description: String(payload.description || '').trim(),
                active: payload.active !== false,
                variants: cleanVariants
            });
            saveProducts(products);
            return { ok: true };
        }

        const idx = products.findIndex((p) => p.id === Number(payload.id));
        if (idx === -1) return { ok: false, error: 'Không tìm thấy sản phẩm cần sửa.' };
        const code = String(payload.code || products[idx].code).trim().toUpperCase();
        if (products.some((p) => p.id !== products[idx].id && p.code.toLowerCase() === code.toLowerCase())) {
            return { ok: false, error: `Mã sản phẩm "${code}" bị trùng.` };
        }

        products[idx] = {
            ...products[idx],
            code,
            name,
            category,
            price,
            img: String(payload.img || '').trim() || FALLBACK_IMG,
            description: String(payload.description || '').trim(),
            active: payload.active !== false,
            variants: cleanVariants
        };
        saveProducts(products);
        return { ok: true };
    }

    function deleteProductById(productId) {
        const products = getProducts();
        const target = products.find((p) => p.id === Number(productId));
        if (!target) return { ok: false, error: 'Không tìm thấy sản phẩm.' };
        saveProducts(products.filter((p) => p.id !== Number(productId)));
        // Gỡ khỏi giỏ hàng nếu đang có
        const cart = getCart().filter((item) => item.productId !== Number(productId));
        saveCart(cart);
        return { ok: true };
    }

    // --- Cart ---
    function getCart() {
        initSeedData();
        return readJson(KEYS.CART, []);
    }

    function saveCart(cart) {
        writeJson(KEYS.CART, cart);
    }

    function addToCart(productId, size, color, qty) {
        const products = getProducts();
        const product = products.find((p) => p.id === Number(productId) && p.active !== false);
        if (!product) return { ok: false, error: 'Sản phẩm không tồn tại hoặc đã ngừng bán.' };

        const variant = findVariant(product, size, color);
        if (!variant) return { ok: false, error: 'Biến thể Size/Màu không hợp lệ.' };

        const addQty = parseInt(qty, 10);
        if (!Number.isFinite(addQty) || addQty <= 0) {
            return { ok: false, error: 'Số lượng phải lớn hơn 0.' };
        }

        const cart = getCart();
        const existingIdx = cart.findIndex(
            (c) => c.productId === product.id && c.size === size && c.color === color
        );
        const currentInCart = existingIdx !== -1 ? cart[existingIdx].qty : 0;

        if (currentInCart + addQty > variant.stock) {
            return {
                ok: false,
                error: `Kho chỉ còn ${variant.stock} sản phẩm (${size} - ${color}). Trong giỏ đã có ${currentInCart}.`
            };
        }

        if (existingIdx !== -1) {
            cart[existingIdx].qty += addQty;
            cart[existingIdx].price = product.price;
        } else {
            cart.push({
                productId: product.id,
                productCode: product.code,
                productName: product.name,
                img: product.img,
                size,
                color,
                qty: addQty,
                price: product.price
            });
        }
        saveCart(cart);
        return { ok: true, cart };
    }

    function updateCartItemQty(productId, size, color, newQty) {
        const cart = getCart();
        const idx = cart.findIndex(
            (c) => c.productId === Number(productId) && c.size === size && c.color === color
        );
        if (idx === -1) return { ok: false, error: 'Không có sản phẩm này trong giỏ.' };

        const qty = parseInt(newQty, 10);
        if (!Number.isFinite(qty) || qty <= 0) {
            cart.splice(idx, 1);
            saveCart(cart);
            return { ok: true, cart };
        }

        const product = getProducts().find((p) => p.id === Number(productId));
        const variant = findVariant(product, size, color);
        const maxStock = variant ? variant.stock : 0;
        if (qty > maxStock) {
            return { ok: false, error: `Số lượng vượt quá tồn kho hiện tại (${maxStock}).` };
        }

        cart[idx].qty = qty;
        saveCart(cart);
        return { ok: true, cart };
    }

    function removeFromCart(productId, size, color) {
        const cart = getCart().filter(
            (c) => !(c.productId === Number(productId) && c.size === size && c.color === color)
        );
        saveCart(cart);
        return cart;
    }

    function clearCart() {
        saveCart([]);
    }

    // --- Orders & Invoices (Phần A3 + A4) ---
    function getOrders() {
        initSeedData();
        return readJson(KEYS.ORDERS, []);
    }

    function saveOrders(orders) {
        writeJson(KEYS.ORDERS, orders);
    }

    function getInvoices() {
        initSeedData();
        return readJson(KEYS.INVOICES, []);
    }

    function saveInvoices(invoices) {
        writeJson(KEYS.INVOICES, invoices);
    }

    function createOrderFromCart({ customerName, customerPhone, customerAddress, paymentMethod, note }) {
        const cart = getCart();
        if (cart.length === 0) {
            return { ok: false, error: 'Giỏ hàng đang trống!' };
        }

        const name = String(customerName || '').trim();
        const phone = String(customerPhone || '').trim();
        const address = String(customerAddress || '').trim();
        if (!name || !phone || !address) {
            return { ok: false, error: 'Vui lòng nhập đầy đủ Họ tên, Số điện thoại và Địa chỉ giao hàng.' };
        }

        const products = getProducts();
        const snapshotItems = [];
        for (const item of cart) {
            const product = products.find((p) => p.id === item.productId);
            const variant = findVariant(product, item.size, item.color);
            if (!product || !variant) {
                return { ok: false, error: `Sản phẩm "${item.productName}" (${item.size}/${item.color}) không còn tồn tại.` };
            }
            if (variant.stock < item.qty) {
                return {
                    ok: false,
                    error: `"${product.name}" (${item.size} - ${item.color}) chỉ còn ${variant.stock} sản phẩm trong kho.`
                };
            }
            snapshotItems.push({
                productId: product.id,
                productCode: product.code,
                productName: product.name,
                size: item.size,
                color: item.color,
                qty: item.qty,
                price: product.price
            });
        }

        const orders = getOrders();
        const nextId = orders.reduce((max, o) => Math.max(max, Number(o.orderId) || 100), 100) + 1;
        const currentUser = getCurrentUser();
        const totalAmount = snapshotItems.reduce((sum, it) => sum + it.qty * it.price, 0);

        const order = {
            orderId: nextId,
            orderCode: `DH-0${nextId}`,
            username: currentUser ? currentUser.username : null,
            customerName: name,
            customerPhone: phone,
            customerAddress: address,
            paymentMethod: paymentMethod || 'Tiền mặt (COD)',
            note: String(note || '').trim(),
            status: ORDER_STATUS.PENDING,
            createdAt: new Date().toISOString(),
            items: snapshotItems,
            totalAmount
        };

        orders.unshift(order);
        saveOrders(orders);
        clearCart();
        return { ok: true, order };
    }

    function approveOrder(orderId) {
        const orders = getOrders();
        const products = getProducts();
        const invoices = getInvoices();
        const staff = getCurrentUser();

        const orderIdx = orders.findIndex((o) => o.orderId === Number(orderId));
        if (orderIdx === -1) return { ok: false, error: 'Không tìm thấy đơn hàng.' };

        const order = orders[orderIdx];
        if (order.status !== ORDER_STATUS.PENDING) {
            return { ok: false, error: `Chỉ duyệt được đơn ở trạng thái "${ORDER_STATUS.PENDING}".` };
        }

        // Bước 1: Kiểm tra tồn kho toàn bộ mặt hàng trước khi trừ (giả lập Transaction)
        const pendingDeductions = [];
        for (const item of order.items || []) {
            const pIdx = products.findIndex((p) => p.id === item.productId);
            if (pIdx === -1) {
                return { ok: false, error: `Sản phẩm "${item.productName}" không còn trong danh mục kho.` };
            }
            const vIdx = (products[pIdx].variants || []).findIndex(
                (v) => v.size === item.size && v.color === item.color
            );
            if (vIdx === -1) {
                return {
                    ok: false,
                    error: `Không tìm thấy biến thể ${item.size} - ${item.color} của "${item.productName}".`
                };
            }
            const available = products[pIdx].variants[vIdx].stock;
            if (available < item.qty) {
                return {
                    ok: false,
                    error: `Kho không đủ hàng cho "${item.productName}" (${item.size} - ${item.color}): còn ${available}, cần ${item.qty}.`
                };
            }
            pendingDeductions.push({ pIdx, vIdx, qty: item.qty });
        }

        // Bước 2: Trừ tồn kho
        for (const d of pendingDeductions) {
            products[d.pIdx].variants[d.vIdx].stock -= d.qty;
        }
        saveProducts(products);

        // Bước 3: Cập nhật trạng thái đơn hàng
        const now = new Date().toISOString();
        order.status = ORDER_STATUS.APPROVED;
        order.approvedAt = now;
        order.approvedBy = staff ? staff.username : 'staff';
        orders[orderIdx] = order;
        saveOrders(orders);

        // Bước 4: Tự động lập & lưu trữ Hóa đơn bán hàng
        const nextInvId = invoices.reduce((max, inv) => Math.max(max, Number(inv.invoiceId) || 1000), 1000) + 1;
        const invoice = {
            invoiceId: nextInvId,
            invoiceCode: `HD-0${order.orderId}`,
            orderId: order.orderId,
            orderCode: order.orderCode,
            customerName: order.customerName,
            customerPhone: order.customerPhone,
            customerAddress: order.customerAddress,
            paymentMethod: order.paymentMethod,
            staffUsername: staff ? staff.username : 'staff',
            staffName: staff ? staff.fullName : 'Nhân viên bán hàng',
            createdAt: now,
            status: 'Hợp lệ',
            items: clone(order.items),
            totalAmount: order.totalAmount
        };
        invoices.unshift(invoice);
        saveInvoices(invoices);

        return { ok: true, order, invoice };
    }

    function cancelOrder(orderId, reason) {
        const orders = getOrders();
        const products = getProducts();
        const invoices = getInvoices();
        const staff = getCurrentUser();

        const orderIdx = orders.findIndex((o) => o.orderId === Number(orderId));
        if (orderIdx === -1) return { ok: false, error: 'Không tìm thấy đơn hàng.' };

        const order = orders[orderIdx];
        if (order.status === ORDER_STATUS.CANCELLED) {
            return { ok: false, error: 'Đơn hàng này đã bị hủy trước đó.' };
        }

        let restocked = false;
        // Nếu đơn đã duyệt (đã trừ kho) thì trả lại số lượng vào kho khi hủy!
        if (order.status === ORDER_STATUS.APPROVED) {
            for (const item of order.items || []) {
                const pIdx = products.findIndex((p) => p.id === item.productId);
                if (pIdx !== -1) {
                    const vIdx = (products[pIdx].variants || []).findIndex(
                        (v) => v.size === item.size && v.color === item.color
                    );
                    if (vIdx !== -1) {
                        products[pIdx].variants[vIdx].stock += item.qty;
                    } else {
                        products[pIdx].variants.push({
                            size: item.size,
                            color: item.color,
                            stock: item.qty
                        });
                    }
                }
            }
            saveProducts(products);
            restocked = true;

            // Đánh dấu hóa đơn tương ứng đã hủy để báo cáo doanh thu không tính trùng
            const invIdx = invoices.findIndex((inv) => inv.orderId === order.orderId && inv.status === 'Hợp lệ');
            if (invIdx !== -1) {
                invoices[invIdx].status = 'Đã hủy';
                invoices[invIdx].cancelledAt = new Date().toISOString();
                saveInvoices(invoices);
            }
        }

        order.status = ORDER_STATUS.CANCELLED;
        order.cancelledAt = new Date().toISOString();
        order.cancelledBy = staff ? staff.username : 'staff';
        if (reason) order.cancelReason = String(reason).trim();
        orders[orderIdx] = order;
        saveOrders(orders);

        return { ok: true, order, restocked };
    }

    // --- Reports & Analytics (A4) ---
    function getSalesReport(fromDateStr, toDateStr) {
        const invoices = getInvoices().filter((inv) => isWithinDateRange(inv.createdAt, fromDateStr, toDateStr));
        const validInvoices = invoices.filter((inv) => inv.status === 'Hợp lệ');
        const cancelledOrders = getOrders().filter(
            (o) => o.status === ORDER_STATUS.CANCELLED && isWithinDateRange(o.cancelledAt || o.createdAt, fromDateStr, toDateStr)
        );

        const totalRevenue = validInvoices.reduce((sum, inv) => sum + (Number(inv.totalAmount) || 0), 0);
        let totalUnitsSold = 0;
        const productStatsMap = new Map();
        const dailyMap = new Map();

        for (const inv of validInvoices) {
            const dayKey = toDateInputValue(new Date(inv.createdAt));
            if (!dailyMap.has(dayKey)) {
                dailyMap.set(dayKey, { date: dayKey, invoiceCount: 0, revenue: 0, units: 0 });
            }
            const dayRow = dailyMap.get(dayKey);
            dayRow.invoiceCount += 1;
            dayRow.revenue += Number(inv.totalAmount) || 0;

            for (const item of inv.items || []) {
                const qty = Number(item.qty) || 0;
                const lineTotal = qty * (Number(item.price) || 0);
                totalUnitsSold += qty;
                dayRow.units += qty;

                const pKey = item.productCode || String(item.productId);
                if (!productStatsMap.has(pKey)) {
                    productStatsMap.set(pKey, {
                        productCode: item.productCode || '—',
                        productName: item.productName,
                        unitsSold: 0,
                        revenue: 0
                    });
                }
                const pRow = productStatsMap.get(pKey);
                pRow.unitsSold += qty;
                pRow.revenue += lineTotal;
            }
        }

        const topProducts = Array.from(productStatsMap.values()).sort((a, b) => b.unitsSold - a.unitsSold || b.revenue - a.revenue);
        const dailyRevenue = Array.from(dailyMap.values()).sort((a, b) => a.date.localeCompare(b.date));
        const lowStockProducts = getProducts()
            .map((p) => ({ ...p, totalStock: getProductTotalStock(p) }))
            .filter((p) => p.totalStock <= 10)
            .sort((a, b) => a.totalStock - b.totalStock);

        return {
            totalRevenue,
            validInvoiceCount: validInvoices.length,
            cancelledCount: cancelledOrders.length,
            totalUnitsSold,
            topProducts,
            dailyRevenue,
            lowStockProducts
        };
    }

    initSeedData();

    global.VStyleStore = {
        ROLE_LABELS,
        ORDER_STATUS,
        FALLBACK_IMG,
        escapeHtml,
        formatCurrency,
        formatDateTime,
        toDateInputValue,
        isWithinDateRange,
        resetDemoData,
        getUsers,
        getCurrentUser,
        setCurrentUser,
        authenticate,
        registerCustomer,
        upsertUser,
        deleteUserById,
        getProducts,
        getProductTotalStock,
        findVariant,
        upsertProduct,
        deleteProductById,
        getCart,
        addToCart,
        updateCartItemQty,
        removeFromCart,
        clearCart,
        getOrders,
        getInvoices,
        createOrderFromCart,
        approveOrder,
        cancelOrder,
        getSalesReport
    };
})(window);
