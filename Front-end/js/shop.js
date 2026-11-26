/**
 * Phân hệ A3 — Người mua hàng (index.html)
 * Chức năng: Xem thông tin & tồn kho, Tìm kiếm, Lọc theo giá bán & tên/loại sản phẩm,
 * Chọn biến thể Size/Màu, Giỏ hàng, Đặt hàng và Xem đơn hàng của tôi.
 */
(function (global) {
    'use strict';

    const S = global.VStyleStore;
    let activeProductId = null;

    function showToast(message, type = 'success') {
        const el = document.getElementById('shopToast');
        if (!el) return;
        el.textContent = message;
        el.className =
            type === 'error'
                ? 'fixed bottom-5 right-5 z-50 px-4 py-3 rounded-lg shadow-lg text-sm font-medium bg-red-600 text-white'
                : 'fixed bottom-5 right-5 z-50 px-4 py-3 rounded-lg shadow-lg text-sm font-medium bg-gray-900 text-white';
        el.classList.remove('hidden');
        clearTimeout(showToast._timer);
        showToast._timer = setTimeout(() => el.classList.add('hidden'), 3200);
    }

    function renderHeaderNav() {
        const user = S.getCurrentUser();
        const authBox = document.getElementById('headerAuthArea');
        const cartCountEl = document.getElementById('cartBadge');

        const cart = S.getCart();
        const totalItems = cart.reduce((sum, item) => sum + (Number(item.qty) || 0), 0);
        if (cartCountEl) cartCountEl.textContent = String(totalItems);

        if (!authBox) return;
        if (!user) {
            authBox.innerHTML = `
                <a href="login.html" class="bg-black text-white px-4 py-2 rounded-lg text-sm font-medium hover:bg-gray-800 transition-colors">
                    Đăng nhập / Đăng ký
                </a>
            `;
            return;
        }

        let workspaceLink = '';
        if (user.role === 1) {
            workspaceLink = `<a href="admin.html" class="text-xs px-3 py-1.5 rounded bg-gray-900 text-white hover:bg-gray-700">Trang Admin</a>`;
        } else if (user.role === 2) {
            workspaceLink = `<a href="staff.html" class="text-xs px-3 py-1.5 rounded bg-blue-700 text-white hover:bg-blue-800">Trang Nhân viên</a>`;
        }

        authBox.innerHTML = `
            <div class="flex items-center gap-2 flex-wrap">
                ${workspaceLink}
                <span class="text-sm text-gray-700">Xin chào, <strong>${S.escapeHtml(user.fullName || user.username)}</strong></span>
                <button type="button" onclick="logout()" class="text-sm text-red-600 hover:text-red-800 font-medium px-2 py-1 rounded border border-red-200 hover:bg-red-50">
                    Đăng xuất
                </button>
            </div>
        `;
    }

    function populateCategoryFilter() {
        const select = document.getElementById('categoryFilter');
        if (!select) return;
        const current = select.value || 'all';
        const categories = Array.from(
            new Set(S.getProducts().filter((p) => p.active !== false).map((p) => p.category || 'Khác'))
        );
        select.innerHTML =
            '<option value="all">Tất cả loại</option>' +
            categories.map((cat) => `<option value="${S.escapeHtml(cat)}">${S.escapeHtml(cat)}</option>`).join('');
        if (categories.includes(current)) select.value = current;
    }

    function filterProducts() {
        const search = (document.getElementById('searchInput')?.value || '').trim().toLowerCase();
        const category = document.getElementById('categoryFilter')?.value || 'all';
        const priceRange = document.getElementById('priceFilter')?.value || 'all';
        const sortBy = document.getElementById('sortFilter')?.value || 'default';

        let list = S.getProducts().filter((p) => p.active !== false);

        if (search) {
            list = list.filter(
                (p) =>
                    p.name.toLowerCase().includes(search) ||
                    (p.code && p.code.toLowerCase().includes(search)) ||
                    (p.description && p.description.toLowerCase().includes(search))
            );
        }

        if (category !== 'all') {
            list = list.filter((p) => (p.category || 'Khác') === category);
        }

        if (priceRange === 'low') list = list.filter((p) => p.price < 300000);
        else if (priceRange === 'mid') list = list.filter((p) => p.price >= 300000 && p.price <= 500000);
        else if (priceRange === 'high') list = list.filter((p) => p.price > 500000);

        if (sortBy === 'price_asc') list.sort((a, b) => a.price - b.price);
        else if (sortBy === 'price_desc') list.sort((a, b) => b.price - a.price);
        else if (sortBy === 'name_asc') list.sort((a, b) => a.name.localeCompare(b.name, 'vi'));

        renderProducts(list);
    }

    function resetFilters() {
        if (document.getElementById('searchInput')) document.getElementById('searchInput').value = '';
        if (document.getElementById('categoryFilter')) document.getElementById('categoryFilter').value = 'all';
        if (document.getElementById('priceFilter')) document.getElementById('priceFilter').value = 'all';
        if (document.getElementById('sortFilter')) document.getElementById('sortFilter').value = 'default';
        filterProducts();
    }

    function renderProducts(data) {
        const list = document.getElementById('productList');
        const countEl = document.getElementById('productCountText');
        if (!list) return;

        if (countEl) countEl.textContent = `Hiển thị ${data.length} sản phẩm`;

        if (data.length === 0) {
            list.innerHTML = `
                <div class="col-span-full bg-white p-10 rounded-xl shadow-sm text-center text-gray-500">
                    <p class="text-base font-medium">Không tìm thấy sản phẩm nào phù hợp.</p>
                    <button type="button" onclick="resetFilters()" class="mt-3 text-sm text-black underline">Xóa bộ lọc</button>
                </div>
            `;
            return;
        }

        list.innerHTML = data
            .map((p) => {
                const totalStock = S.getProductTotalStock(p);
                const inStock = totalStock > 0;
                const sizes = Array.from(new Set((p.variants || []).map((v) => v.size))).join(', ');
                const stockBadge = inStock
                    ? `<span class="text-xs px-2 py-0.5 rounded-full bg-green-100 text-green-800 font-medium">Tồn kho: ${totalStock}</span>`
                    : `<span class="text-xs px-2 py-0.5 rounded-full bg-red-100 text-red-700 font-medium">Hết hàng</span>`;

                return `
                    <article class="card bg-white p-4 shadow-sm border border-gray-100 flex flex-col justify-between">
                        <div>
                            <div class="relative mb-3">
                                <img src="${S.escapeHtml(p.img)}" alt="${S.escapeHtml(p.name)}"
                                     onerror="this.onerror=null;this.src='${S.FALLBACK_IMG}'"
                                     class="w-full h-52 object-cover rounded-lg bg-gray-100">
                                <span class="absolute top-2 left-2 text-xs px-2 py-0.5 rounded bg-white/90 text-gray-700 font-medium shadow-sm">
                                    ${S.escapeHtml(p.category || 'Thời trang')}
                                </span>
                            </div>
                            <div class="flex items-start justify-between gap-2 mb-1">
                                <h3 class="font-semibold text-gray-900 leading-snug">${S.escapeHtml(p.name)}</h3>
                            </div>
                            <p class="text-xs text-gray-500 mb-2">Mã: ${S.escapeHtml(p.code)} | Size: ${S.escapeHtml(sizes || '—')}</p>
                            <div class="flex items-center justify-between mb-3">
                                <p class="text-red-600 font-bold text-lg">${S.formatCurrency(p.price)}</p>
                                ${stockBadge}
                            </div>
                        </div>
                        <button type="button"
                            onclick="openProductModal(${p.id})"
                            class="w-full py-2.5 rounded-lg font-medium text-sm transition-colors ${
                                inStock
                                    ? 'bg-black text-white hover:bg-gray-800'
                                    : 'bg-gray-200 text-gray-500 hover:bg-gray-300'
                            }">
                            ${inStock ? 'Xem chi tiết & Mua' : 'Xem chi tiết (Hết hàng)'}
                        </button>
                    </article>
                `;
            })
            .join('');
    }

    function openProductModal(productId) {
        const product = S.getProducts().find((p) => p.id === Number(productId));
        if (!product) return;
        activeProductId = product.id;

        const dialog = document.getElementById('productDetailModal');
        if (!dialog) return;

        document.getElementById('detailImg').src = product.img || S.FALLBACK_IMG;
        document.getElementById('detailImg').onerror = function () {
            this.onerror = null;
            this.src = S.FALLBACK_IMG;
        };
        document.getElementById('detailCategory').textContent = `${product.category || 'Thời trang'} • Mã ${product.code}`;
        document.getElementById('detailName').textContent = product.name;
        document.getElementById('detailPrice').textContent = S.formatCurrency(product.price);
        document.getElementById('detailDesc').textContent = product.description || 'Sản phẩm thời trang V-Style chính hãng.';

        const totalStock = S.getProductTotalStock(product);
        document.getElementById('detailTotalStock').textContent = `Tổng tồn kho: ${totalStock} sản phẩm`;

        const variantSelect = document.getElementById('detailVariantSelect');
        variantSelect.innerHTML = (product.variants || [])
            .map((v, idx) => {
                const disabled = v.stock <= 0 ? 'disabled' : '';
                const label = `${v.size} - ${v.color} (Còn: ${v.stock})`;
                return `<option value="${idx}" ${disabled}>${S.escapeHtml(label)}</option>`;
            })
            .join('');

        // Tự động chọn biến thể đầu tiên còn hàng
        const firstAvailableIdx = (product.variants || []).findIndex((v) => v.stock > 0);
        if (firstAvailableIdx !== -1) {
            variantSelect.value = String(firstAvailableIdx);
        }

        updateDetailVariantStock();
        dialog.showModal();
    }

    function updateDetailVariantStock() {
        const product = S.getProducts().find((p) => p.id === activeProductId);
        if (!product) return;
        const variantIdx = parseInt(document.getElementById('detailVariantSelect')?.value || '0', 10);
        const variant = (product.variants || [])[variantIdx];
        const qtyInput = document.getElementById('detailQtyInput');
        const stockHint = document.getElementById('detailVariantStockHint');
        const addBtn = document.getElementById('detailAddToCartBtn');

        if (!variant || variant.stock <= 0) {
            if (stockHint) stockHint.textContent = 'Phiên bản này hiện đã hết hàng.';
            if (qtyInput) {
                qtyInput.value = '0';
                qtyInput.max = '0';
                qtyInput.disabled = true;
            }
            if (addBtn) addBtn.disabled = true;
            return;
        }

        if (stockHint) stockHint.textContent = `Còn sẵn ${variant.stock} sản phẩm cho Size ${variant.size} - Màu ${variant.color}.`;
        if (qtyInput) {
            qtyInput.disabled = false;
            qtyInput.min = '1';
            qtyInput.max = String(variant.stock);
            if (Number(qtyInput.value) < 1 || Number(qtyInput.value) > variant.stock) {
                qtyInput.value = '1';
            }
        }
        if (addBtn) addBtn.disabled = false;
    }

    function addDetailToCart() {
        const product = S.getProducts().find((p) => p.id === activeProductId);
        if (!product) return;
        const variantIdx = parseInt(document.getElementById('detailVariantSelect')?.value || '0', 10);
        const variant = (product.variants || [])[variantIdx];
        const qty = parseInt(document.getElementById('detailQtyInput')?.value || '1', 10);

        if (!variant) {
            showToast('Vui lòng chọn Size và Màu còn hàng.', 'error');
            return;
        }

        const res = S.addToCart(product.id, variant.size, variant.color, qty);
        if (!res.ok) {
            showToast(res.error, 'error');
            return;
        }

        document.getElementById('productDetailModal')?.close();
        renderHeaderNav();
        showToast(`Đã thêm ${qty} × "${product.name}" (${variant.size} - ${variant.color}) vào giỏ!`);
    }

    function openCartModal() {
        renderCartModal();
        const user = S.getCurrentUser();
        if (user) {
            if (document.getElementById('checkoutName') && !document.getElementById('checkoutName').value) {
                document.getElementById('checkoutName').value = user.fullName || user.username;
            }
            if (document.getElementById('checkoutPhone') && !document.getElementById('checkoutPhone').value) {
                document.getElementById('checkoutPhone').value = user.phone || '';
            }
            if (document.getElementById('checkoutAddress') && !document.getElementById('checkoutAddress').value) {
                document.getElementById('checkoutAddress').value = user.address || '';
            }
        }
        document.getElementById('cartModal')?.showModal();
    }

    function renderCartModal() {
        const cart = S.getCart();
        const container = document.getElementById('cartItemsList');
        const totalEl = document.getElementById('cartTotalAmount');
        const checkoutBtn = document.getElementById('checkoutSubmitBtn');
        if (!container) return;

        if (cart.length === 0) {
            container.innerHTML = `<p class="text-sm text-gray-500 py-6 text-center">Giỏ hàng của bạn đang trống.</p>`;
            if (totalEl) totalEl.textContent = S.formatCurrency(0);
            if (checkoutBtn) checkoutBtn.disabled = true;
            return;
        }

        if (checkoutBtn) checkoutBtn.disabled = false;
        let total = 0;

        container.innerHTML = cart
            .map((item, idx) => {
                const sub = item.qty * item.price;
                total += sub;
                return `
                    <div class="flex items-center justify-between gap-3 py-3 border-b border-gray-100">
                        <div class="min-w-0 flex-1">
                            <p class="font-medium text-sm text-gray-900 truncate">${S.escapeHtml(item.productName)}</p>
                            <p class="text-xs text-gray-500">Size: ${S.escapeHtml(item.size)} | Màu: ${S.escapeHtml(item.color)} • ${S.formatCurrency(item.price)}</p>
                        </div>
                        <div class="flex items-center gap-1.5">
                            <button type="button" onclick="changeCartQty(${idx}, ${item.qty - 1})"
                                class="w-7 h-7 rounded border border-gray-300 text-sm hover:bg-gray-100">-</button>
                            <span class="w-7 text-center text-sm font-semibold">${item.qty}</span>
                            <button type="button" onclick="changeCartQty(${idx}, ${item.qty + 1})"
                                class="w-7 h-7 rounded border border-gray-300 text-sm hover:bg-gray-100">+</button>
                        </div>
                        <div class="text-right w-24">
                            <p class="text-sm font-semibold text-gray-900">${S.formatCurrency(sub)}</p>
                            <button type="button" onclick="removeCartLine(${idx})"
                                class="text-xs text-red-500 hover:underline">Xóa</button>
                        </div>
                    </div>
                `;
            })
            .join('');

        if (totalEl) totalEl.textContent = S.formatCurrency(total);
    }

    function changeCartQty(index, newQty) {
        const item = S.getCart()[index];
        if (!item) return;
        const res = S.updateCartItemQty(item.productId, item.size, item.color, newQty);
        if (!res.ok) {
            showToast(res.error, 'error');
            return;
        }
        renderCartModal();
        renderHeaderNav();
    }

    function removeCartLine(index) {
        const item = S.getCart()[index];
        if (!item) return;
        S.removeFromCart(item.productId, item.size, item.color);
        renderCartModal();
        renderHeaderNav();
    }

    function submitCheckout(event) {
        event.preventDefault();
        const res = S.createOrderFromCart({
            customerName: document.getElementById('checkoutName')?.value,
            customerPhone: document.getElementById('checkoutPhone')?.value,
            customerAddress: document.getElementById('checkoutAddress')?.value,
            paymentMethod: document.getElementById('checkoutPayment')?.value,
            note: document.getElementById('checkoutNote')?.value
        });

        if (!res.ok) {
            showToast(res.error, 'error');
            return;
        }

        document.getElementById('cartModal')?.close();
        document.getElementById('checkoutForm')?.reset();
        renderHeaderNav();
        filterProducts();
        showToast(`Đặt hàng thành công (${res.order.orderCode})! Đơn đang chờ nhân viên duyệt.`);
    }

    function openMyOrdersModal() {
        const container = document.getElementById('myOrdersList');
        const user = S.getCurrentUser();
        if (!container) return;

        let orders = S.getOrders();
        if (user && user.role === 3) {
            orders = orders.filter((o) => o.username === user.username || o.customerName === user.fullName);
        }

        if (orders.length === 0) {
            container.innerHTML = `<p class="text-sm text-gray-500 py-6 text-center">Chưa có đơn hàng nào.</p>`;
        } else {
            container.innerHTML = orders
                .map((o) => {
                    let badge = 'bg-yellow-100 text-yellow-800';
                    if (o.status === S.ORDER_STATUS.APPROVED) badge = 'bg-green-100 text-green-800';
                    if (o.status === S.ORDER_STATUS.CANCELLED) badge = 'bg-red-100 text-red-800';

                    const itemsHtml = (o.items || [])
                        .map(
                            (it) =>
                                `<li class="text-xs text-gray-600">• ${S.escapeHtml(it.productName)} (${S.escapeHtml(it.size)} - ${S.escapeHtml(it.color)}) × ${it.qty} = ${S.formatCurrency(it.qty * it.price)}</li>`
                        )
                        .join('');

                    return `
                        <div class="border border-gray-200 rounded-lg p-3 mb-3 bg-gray-50">
                            <div class="flex justify-between items-center mb-1">
                                <span class="font-bold text-sm">${S.escapeHtml(o.orderCode)}</span>
                                <span class="text-xs px-2 py-0.5 rounded-full font-semibold ${badge}">${S.escapeHtml(o.status)}</span>
                            </div>
                            <p class="text-xs text-gray-500 mb-2">Ngày đặt: ${S.formatDateTime(o.createdAt)} | Khách: ${S.escapeHtml(o.customerName)} (${S.escapeHtml(o.customerPhone)})</p>
                            <ul class="space-y-0.5 mb-2">${itemsHtml}</ul>
                            <div class="flex justify-between text-sm font-semibold border-t border-gray-200 pt-2">
                                <span>${S.escapeHtml(o.paymentMethod || '')}</span>
                                <span class="text-red-600">${S.formatCurrency(o.totalAmount)}</span>
                            </div>
                        </div>
                    `;
                })
                .join('');
        }

        document.getElementById('myOrdersModal')?.showModal();
    }

    document.addEventListener('DOMContentLoaded', () => {
        renderHeaderNav();
        populateCategoryFilter();
        filterProducts();

        document.getElementById('searchInput')?.addEventListener('input', filterProducts);
        document.getElementById('categoryFilter')?.addEventListener('change', filterProducts);
        document.getElementById('priceFilter')?.addEventListener('change', filterProducts);
        document.getElementById('sortFilter')?.addEventListener('change', filterProducts);
        document.getElementById('detailVariantSelect')?.addEventListener('change', updateDetailVariantStock);
        document.getElementById('checkoutForm')?.addEventListener('submit', submitCheckout);
    });

    global.filterProducts = filterProducts;
    global.resetFilters = resetFilters;
    global.openProductModal = openProductModal;
    global.addDetailToCart = addDetailToCart;
    global.openCartModal = openCartModal;
    global.changeCartQty = changeCartQty;
    global.removeCartLine = removeCartLine;
    global.openMyOrdersModal = openMyOrdersModal;
})(window);
