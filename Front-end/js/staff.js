/**
 * Phân hệ A4 — Nhân viên bán hàng (staff.html)
 * 4 nghiệp vụ đầy đủ:
 * 1. Duyệt đơn (giảm tồn kho + lập hóa đơn) & Hủy đơn (trả lại tồn kho nếu đã duyệt)
 * 2. Xem hóa đơn bán hàng theo thời điểm tùy chọn, In & Lưu trữ hóa đơn
 * 3. Xem thống kê, báo cáo bán hàng
 * 4. Thêm, xóa, sửa sản phẩm (kèm biến thể Size/Màu & Số lượng tồn)
 */
(function (global) {
    'use strict';

    const S = global.VStyleStore;
    let activeInvoiceForPrint = null;

    function showToast(msg, isError = false) {
        const el = document.getElementById('staffToast');
        if (!el) return;
        el.textContent = msg;
        el.className = isError
            ? 'fixed bottom-5 right-5 z-50 px-4 py-3 rounded-lg shadow-lg text-sm font-medium bg-red-600 text-white no-print'
            : 'fixed bottom-5 right-5 z-50 px-4 py-3 rounded-lg shadow-lg text-sm font-medium bg-gray-900 text-white no-print';
        el.classList.remove('hidden');
        clearTimeout(showToast._timer);
        showToast._timer = setTimeout(() => el.classList.add('hidden'), 3200);
    }

    function switchStaffTab(tabName) {
        const tabs = ['orders', 'invoices', 'reports', 'products'];
        tabs.forEach((name) => {
            const panel = document.getElementById(`tab-${name}`);
            const btn = document.getElementById(`nav-${name}`);
            if (panel) panel.classList.toggle('hidden', name !== tabName);
            if (btn) {
                btn.className =
                    name === tabName
                        ? 'w-full text-left block p-2.5 bg-blue-700 rounded-lg font-semibold text-white'
                        : 'w-full text-left block p-2.5 hover:bg-blue-700/70 rounded-lg text-blue-100 transition-colors';
            }
        });

        if (tabName === 'orders') loadOrders();
        else if (tabName === 'invoices') loadInvoices();
        else if (tabName === 'reports') loadReport();
        else if (tabName === 'products') loadStaffProducts();
    }

    // =========================================================================
    // TAB 1: ĐƠN HÀNG (DUYỆT GIẢM KHO / HỦY TRẢ KHO)
    // =========================================================================
    function loadOrders() {
        const orderList = document.getElementById('orderList');
        if (!orderList) return;

        const statusFilter = document.getElementById('orderStatusFilter')?.value || 'all';
        const search = (document.getElementById('orderSearchInput')?.value || '').trim().toLowerCase();

        const orders = S.getOrders().filter((o) => {
            const matchStatus = statusFilter === 'all' || o.status === statusFilter;
            const matchSearch =
                !search ||
                (o.orderCode || '').toLowerCase().includes(search) ||
                (o.customerName || '').toLowerCase().includes(search) ||
                (o.customerPhone || '').includes(search);
            return matchStatus && matchSearch;
        });

        if (orders.length === 0) {
            orderList.innerHTML = `<div class="bg-white p-8 rounded-lg shadow-sm text-center text-gray-500 text-sm">Không có đơn hàng nào khớp bộ lọc.</div>`;
            return;
        }

        orderList.innerHTML = orders
            .map((o) => {
                let borderClass = 'border-yellow-400';
                let badgeClass = 'bg-yellow-100 text-yellow-800';
                if (o.status === S.ORDER_STATUS.APPROVED) {
                    borderClass = 'border-green-500';
                    badgeClass = 'bg-green-100 text-green-800';
                } else if (o.status === S.ORDER_STATUS.CANCELLED) {
                    borderClass = 'border-red-500';
                    badgeClass = 'bg-red-100 text-red-800';
                }

                const itemsHtml = (o.items || [])
                    .map(
                        (it) =>
                            `<span class="inline-block bg-gray-100 text-gray-800 text-xs px-2 py-1 rounded mr-1.5 mb-1">
                                ${S.escapeHtml(it.productName)} (${S.escapeHtml(it.size)}/${S.escapeHtml(it.color)}) × <strong>${it.qty}</strong>
                            </span>`
                    )
                    .join('');

                let actionsHtml = '';
                if (o.status === S.ORDER_STATUS.PENDING) {
                    actionsHtml = `
                        <button type="button" onclick="duyetDon(${o.orderId})"
                            class="bg-green-600 hover:bg-green-700 text-white text-sm px-3 py-1.5 rounded-lg font-medium transition-colors">
                            Duyệt & Xuất HĐ
                        </button>
                        <button type="button" onclick="huyDon(${o.orderId}, false)"
                            class="bg-red-500 hover:bg-red-600 text-white text-sm px-3 py-1.5 rounded-lg font-medium transition-colors">
                            Hủy đơn
                        </button>
                    `;
                } else if (o.status === S.ORDER_STATUS.APPROVED) {
                    actionsHtml = `
                        <button type="button" onclick="openInvoiceByOrderId(${o.orderId})"
                            class="bg-blue-600 hover:bg-blue-700 text-white text-sm px-3 py-1.5 rounded-lg font-medium transition-colors">
                            Xem / In HĐ
                        </button>
                        <button type="button" onclick="huyDon(${o.orderId}, true)"
                            class="bg-amber-600 hover:bg-amber-700 text-white text-sm px-3 py-1.5 rounded-lg font-medium transition-colors">
                            Hủy & Hoàn kho
                        </button>
                    `;
                } else {
                    actionsHtml = `<span class="text-xs text-gray-400 italic">Đã hủy lúc ${S.formatDateTime(o.cancelledAt)}</span>`;
                }

                return `
                    <div class="bg-white p-4 shadow-sm rounded-lg flex flex-col md:flex-row md:justify-between md:items-center gap-4 border-l-4 ${borderClass}">
                        <div class="space-y-1 flex-1">
                            <div class="flex items-center gap-2 flex-wrap">
                                <h3 class="font-bold text-gray-900">${S.escapeHtml(o.orderCode)}</h3>
                                <span class="text-xs px-2.5 py-0.5 rounded-full font-semibold ${badgeClass}">${S.escapeHtml(o.status)}</span>
                                <span class="text-xs text-gray-500">Đặt lúc: ${S.formatDateTime(o.createdAt)}</span>
                            </div>
                            <p class="text-sm text-gray-700">
                                Khách hàng: <strong>${S.escapeHtml(o.customerName)}</strong> (${S.escapeHtml(o.customerPhone || '—')}) • ${S.escapeHtml(o.customerAddress || '—')}
                            </p>
                            <div class="pt-1">${itemsHtml}</div>
                            <p class="text-sm font-semibold text-gray-900">
                                Tổng tiền: <span class="text-red-600">${S.formatCurrency(o.totalAmount)}</span>
                                <span class="text-xs font-normal text-gray-500 ml-2">(${S.escapeHtml(o.paymentMethod || '')})</span>
                            </p>
                        </div>
                        <div class="flex flex-wrap gap-2 items-center shrink-0">
                            ${actionsHtml}
                        </div>
                    </div>
                `;
            })
            .join('');
    }

    function duyetDon(orderId) {
        const res = S.approveOrder(orderId);
        if (!res.ok) {
            showToast(res.error, true);
            return;
        }
        loadOrders();
        showToast(`Đã duyệt ${res.order.orderCode}, trừ tồn kho và lưu hóa đơn ${res.invoice.invoiceCode}!`);
    }

    function huyDon(orderId, willRestock) {
        const msg = willRestock
            ? 'Đơn hàng này đã duyệt và đã trừ kho. Khi hủy, số lượng sản phẩm sẽ được HOÀN TRẢ lại vào kho. Xác nhận hủy?'
            : 'Bạn có chắc chắn muốn hủy đơn hàng đang chờ duyệt này?';
        if (!confirm(msg)) return;

        const res = S.cancelOrder(orderId);
        if (!res.ok) {
            showToast(res.error, true);
            return;
        }
        loadOrders();
        showToast(
            res.restocked
                ? `Đã hủy ${res.order.orderCode} và hoàn trả số lượng sản phẩm về kho!`
                : `Đã hủy ${res.order.orderCode}.`
        );
    }

    // =========================================================================
    // TAB 2: HÓA ĐƠN BÁN HÀNG (LƯU TRỮ, LỌC THỜI ĐIỂM TÙY CHỌN, IN)
    // =========================================================================
    function loadInvoices() {
        const tbody = document.getElementById('invoiceTableBody');
        if (!tbody) return;

        const fromDate = document.getElementById('invoiceFromDate')?.value || '';
        const toDate = document.getElementById('invoiceToDate')?.value || '';
        const statusFilter = document.getElementById('invoiceStatusFilter')?.value || 'all';
        const search = (document.getElementById('invoiceSearchInput')?.value || '').trim().toLowerCase();

        const invoices = S.getInvoices().filter((inv) => {
            const matchDate = S.isWithinDateRange(inv.createdAt, fromDate, toDate);
            const matchStatus = statusFilter === 'all' || inv.status === statusFilter;
            const matchSearch =
                !search ||
                (inv.invoiceCode || '').toLowerCase().includes(search) ||
                (inv.orderCode || '').toLowerCase().includes(search) ||
                (inv.customerName || '').toLowerCase().includes(search);
            return matchDate && matchStatus && matchSearch;
        });

        const summaryEl = document.getElementById('invoiceFilterSummary');
        if (summaryEl) {
            const validTotal = invoices
                .filter((i) => i.status === 'Hợp lệ')
                .reduce((sum, i) => sum + (Number(i.totalAmount) || 0), 0);
            summaryEl.textContent = `Tìm thấy ${invoices.length} hóa đơn • Tổng tiền hợp lệ: ${S.formatCurrency(validTotal)}`;
        }

        if (invoices.length === 0) {
            tbody.innerHTML = `<tr><td colspan="7" class="p-6 text-center text-gray-500 text-sm">Không có hóa đơn nào trong khoảng thời gian đã chọn.</td></tr>`;
            return;
        }

        tbody.innerHTML = invoices
            .map((inv) => {
                const badge =
                    inv.status === 'Hợp lệ'
                        ? '<span class="px-2 py-0.5 rounded-full text-xs bg-green-100 text-green-800 font-medium">Hợp lệ</span>'
                        : '<span class="px-2 py-0.5 rounded-full text-xs bg-red-100 text-red-700 font-medium">Đã hủy</span>';

                return `
                    <tr class="border-b hover:bg-gray-50">
                        <td class="p-3 font-bold text-sm">${S.escapeHtml(inv.invoiceCode)}</td>
                        <td class="p-3 text-xs text-gray-600">${S.formatDateTime(inv.createdAt)}</td>
                        <td class="p-3 text-sm">
                            <div class="font-medium">${S.escapeHtml(inv.customerName)}</div>
                            <div class="text-xs text-gray-500">${S.escapeHtml(inv.customerPhone || '')}</div>
                        </td>
                        <td class="p-3 text-xs text-gray-600">${S.escapeHtml(inv.staffName || inv.staffUsername)}</td>
                        <td class="p-3 text-sm font-semibold text-red-600">${S.formatCurrency(inv.totalAmount)}</td>
                        <td class="p-3">${badge}</td>
                        <td class="p-3 space-x-2 whitespace-nowrap">
                            <button type="button" onclick="openInvoiceModal(${inv.invoiceId})"
                                class="text-blue-600 hover:text-blue-800 text-sm font-medium">
                                Xem & In
                            </button>
                            <button type="button" onclick="downloadInvoiceText(${inv.invoiceId})"
                                class="text-gray-600 hover:text-black text-sm font-medium">
                                Tải lưu trữ
                            </button>
                        </td>
                    </tr>
                `;
            })
            .join('');
    }

    function resetInvoiceFilter() {
        if (document.getElementById('invoiceFromDate')) document.getElementById('invoiceFromDate').value = '';
        if (document.getElementById('invoiceToDate')) document.getElementById('invoiceToDate').value = '';
        if (document.getElementById('invoiceStatusFilter')) document.getElementById('invoiceStatusFilter').value = 'all';
        if (document.getElementById('invoiceSearchInput')) document.getElementById('invoiceSearchInput').value = '';
        loadInvoices();
    }

    function openInvoiceByOrderId(orderId) {
        const inv = S.getInvoices().find((i) => i.orderId === Number(orderId));
        if (!inv) {
            showToast('Chưa tìm thấy hóa đơn lưu trữ cho đơn hàng này.', true);
            return;
        }
        openInvoiceModal(inv.invoiceId);
    }

    function openInvoiceModal(invoiceId) {
        const inv = S.getInvoices().find((i) => i.invoiceId === Number(invoiceId));
        const dialog = document.getElementById('invoicePrintModal');
        const body = document.getElementById('printArea');
        if (!inv || !dialog || !body) return;

        activeInvoiceForPrint = inv;
        const rowsHtml = (inv.items || [])
            .map((it, idx) => {
                const sub = it.qty * it.price;
                return `
                    <tr class="border-b border-gray-300">
                        <td class="py-2 px-2 text-center">${idx + 1}</td>
                        <td class="py-2 px-2">${S.escapeHtml(it.productName)} <span class="text-xs text-gray-500">(${S.escapeHtml(it.size)} - ${S.escapeHtml(it.color)})</span></td>
                        <td class="py-2 px-2 text-center">${it.qty}</td>
                        <td class="py-2 px-2 text-right">${S.formatCurrency(it.price)}</td>
                        <td class="py-2 px-2 text-right font-medium">${S.formatCurrency(sub)}</td>
                    </tr>
                `;
            })
            .join('');

        body.innerHTML = `
            <div class="border-b-2 border-gray-800 pb-4 mb-4 flex justify-between items-start">
                <div>
                    <h2 class="text-2xl font-bold tracking-tight">V-STYLE SHOP</h2>
                    <p class="text-xs text-gray-600">Cửa hàng Thời trang Nam Nữ • TP. Hồ Chí Minh</p>
                </div>
                <div class="text-right text-xs">
                    <p class="font-bold text-sm">Số HĐ: ${S.escapeHtml(inv.invoiceCode)}</p>
                    <p>Đơn hàng: ${S.escapeHtml(inv.orderCode)}</p>
                    <p>Ngày lập: ${S.formatDateTime(inv.createdAt)}</p>
                    <p class="font-semibold ${inv.status === 'Hợp lệ' ? 'text-green-700' : 'text-red-600'}">Trạng thái: ${S.escapeHtml(inv.status)}</p>
                </div>
            </div>
            <h3 class="text-center text-lg font-bold tracking-wide mb-4">HÓA ĐƠN BÁN HÀNG</h3>
            <div class="grid grid-cols-1 md:grid-cols-2 gap-2 text-sm mb-4 bg-gray-50 p-3 rounded border border-gray-200">
                <p><strong>Khách hàng:</strong> ${S.escapeHtml(inv.customerName)}</p>
                <p><strong>Điện thoại:</strong> ${S.escapeHtml(inv.customerPhone || '—')}</p>
                <p><strong>Địa chỉ:</strong> ${S.escapeHtml(inv.customerAddress || '—')}</p>
                <p><strong>Nhân viên lập:</strong> ${S.escapeHtml(inv.staffName || inv.staffUsername)}</p>
                <p><strong>Thanh toán:</strong> ${S.escapeHtml(inv.paymentMethod || 'Tiền mặt (COD)')}</p>
            </div>
            <table class="w-full text-sm border border-gray-300 mb-4">
                <thead class="bg-gray-100 border-b border-gray-300">
                    <tr>
                        <th class="py-2 px-2 text-center w-12">STT</th>
                        <th class="py-2 px-2 text-left">Mặt hàng (Size - Màu)</th>
                        <th class="py-2 px-2 text-center w-16">SL</th>
                        <th class="py-2 px-2 text-right w-28">Đơn giá</th>
                        <th class="py-2 px-2 text-right w-32">Thành tiền</th>
                    </tr>
                </thead>
                <tbody>${rowsHtml}</tbody>
                <tfoot>
                    <tr class="bg-gray-100 font-bold">
                        <td colspan="4" class="py-2.5 px-3 text-right">Tổng tiền thanh toán</td>
                        <td class="py-2.5 px-2 text-right text-red-600 text-base">${S.formatCurrency(inv.totalAmount)}</td>
                    </tr>
                </tfoot>
            </table>
            <div class="flex justify-between text-xs text-gray-600 pt-4">
                <div class="text-center w-40">
                    <p class="font-semibold">Người mua hàng</p>
                    <p class="mt-8 italic">(Ký, ghi rõ họ tên)</p>
                </div>
                <div class="text-center w-40">
                    <p class="font-semibold">Nhân viên bán hàng</p>
                    <p class="mt-8 italic">${S.escapeHtml(inv.staffName || inv.staffUsername)}</p>
                </div>
            </div>
        `;

        dialog.showModal();
    }

    function printCurrentInvoice() {
        if (!activeInvoiceForPrint) return;
        global.print();
    }

    function downloadInvoiceText(invoiceId) {
        const inv = S.getInvoices().find((i) => i.invoiceId === Number(invoiceId));
        if (!inv) return;

        const lines = [
            '========================================',
            '            V-STYLE SHOP',
            '          HÓA ĐƠN BÁN HÀNG',
            '========================================',
            `Số hóa đơn : ${inv.invoiceCode} (${inv.status})`,
            `Mã đơn     : ${inv.orderCode}`,
            `Ngày lập   : ${S.formatDateTime(inv.createdAt)}`,
            `Khách hàng : ${inv.customerName} (${inv.customerPhone || '—'})`,
            `Địa chỉ    : ${inv.customerAddress || '—'}`,
            `Nhân viên  : ${inv.staffName || inv.staffUsername}`,
            `Thanh toán : ${inv.paymentMethod || 'COD'}`,
            '----------------------------------------',
            'CHI TIẾT MẶT HÀNG:'
        ];

        (inv.items || []).forEach((it, idx) => {
            lines.push(
                `${idx + 1}. ${it.productName} [${it.size}/${it.color}] x${it.qty} @ ${S.formatCurrency(it.price)} = ${S.formatCurrency(it.qty * it.price)}`
            );
        });
        lines.push('----------------------------------------');
        lines.push(`TỔNG CỘNG: ${S.formatCurrency(inv.totalAmount)}`);
        lines.push('========================================');

        const blob = new Blob([lines.join('\n')], { type: 'text/plain;charset=utf-8' });
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `${inv.invoiceCode}.txt`;
        document.body.appendChild(a);
        a.click();
        a.remove();
        URL.revokeObjectURL(url);
        showToast(`Đã tải xuống bản lưu trữ ${inv.invoiceCode}.txt`);
    }

    // =========================================================================
    // TAB 3: THỐNG KÊ & BÁO CÁO BÁN HÀNG
    // =========================================================================
    function loadReport() {
        const fromDate = document.getElementById('reportFromDate')?.value || '';
        const toDate = document.getElementById('reportToDate')?.value || '';
        const report = S.getSalesReport(fromDate, toDate);

        document.getElementById('repRevenue').textContent = S.formatCurrency(report.totalRevenue);
        document.getElementById('repInvoiceCount').textContent = String(report.validInvoiceCount);
        document.getElementById('repUnitsSold').textContent = String(report.totalUnitsSold);
        document.getElementById('repCancelledCount').textContent = String(report.cancelledCount);

        const topBody = document.getElementById('reportTopProductsBody');
        if (topBody) {
            topBody.innerHTML =
                report.topProducts.length === 0
                    ? '<tr><td colspan="4" class="p-4 text-center text-gray-500 text-sm">Chưa có dữ liệu bán hàng trong khoảng thời gian này.</td></tr>'
                    : report.topProducts
                          .map(
                              (item, i) => `
                            <tr class="border-b">
                                <td class="p-2.5 text-sm">${i + 1}</td>
                                <td class="p-2.5 text-sm font-medium">${S.escapeHtml(item.productName)} <span class="text-xs text-gray-400">(${S.escapeHtml(item.productCode)})</span></td>
                                <td class="p-2.5 text-sm text-center font-semibold">${item.unitsSold}</td>
                                <td class="p-2.5 text-sm text-right font-semibold text-red-600">${S.formatCurrency(item.revenue)}</td>
                            </tr>`
                          )
                          .join('');
        }

        const dailyBody = document.getElementById('reportDailyBody');
        if (dailyBody) {
            const maxRev = Math.max(1, ...report.dailyRevenue.map((d) => d.revenue));
            dailyBody.innerHTML =
                report.dailyRevenue.length === 0
                    ? '<tr><td colspan="4" class="p-4 text-center text-gray-500 text-sm">Chưa có doanh thu theo ngày.</td></tr>'
                    : report.dailyRevenue
                          .map((d) => {
                              const pct = Math.round((d.revenue / maxRev) * 100);
                              return `
                                <tr class="border-b">
                                    <td class="p-2.5 text-sm font-mono">${S.escapeHtml(d.date)}</td>
                                    <td class="p-2.5 text-sm text-center">${d.invoiceCount}</td>
                                    <td class="p-2.5 text-sm text-center">${d.units}</td>
                                    <td class="p-2.5 text-sm">
                                        <div class="flex items-center gap-2">
                                            <div class="flex-1 bg-gray-100 h-2.5 rounded overflow-hidden">
                                                <div class="bg-blue-600 h-full" style="width:${pct}%"></div>
                                            </div>
                                            <span class="font-semibold text-right w-28">${S.formatCurrency(d.revenue)}</span>
                                        </div>
                                    </td>
                                </tr>`;
                          })
                          .join('');
        }

        const lowBody = document.getElementById('reportLowStockBody');
        if (lowBody) {
            lowBody.innerHTML =
                report.lowStockProducts.length === 0
                    ? '<tr><td colspan="3" class="p-4 text-center text-gray-500 text-sm">Tất cả sản phẩm đều còn tồn kho dồi dào (> 10).</td></tr>'
                    : report.lowStockProducts
                          .map(
                              (p) => `
                            <tr class="border-b">
                                <td class="p-2.5 text-sm font-medium">${S.escapeHtml(p.name)}</td>
                                <td class="p-2.5 text-xs text-gray-600">${S.escapeHtml(p.category)}</td>
                                <td class="p-2.5 text-sm text-right font-bold ${p.totalStock === 0 ? 'text-red-600' : 'text-amber-600'}">${p.totalStock}</td>
                            </tr>`
                          )
                          .join('');
        }
    }

    function setReportQuickRange(mode) {
        const fromEl = document.getElementById('reportFromDate');
        const toEl = document.getElementById('reportToDate');
        if (!fromEl || !toEl) return;

        const now = new Date();
        if (mode === 'all') {
            fromEl.value = '';
            toEl.value = '';
        } else if (mode === 'today') {
            const today = S.toDateInputValue(now);
            fromEl.value = today;
            toEl.value = today;
        } else if (mode === 'month') {
            const firstDay = new Date(now.getFullYear(), now.getMonth(), 1);
            fromEl.value = S.toDateInputValue(firstDay);
            toEl.value = S.toDateInputValue(now);
        }
        loadReport();
    }

    // =========================================================================
    // TAB 4: QUẢN LÝ SẢN PHẨM (THÊM, XÓA, SỬA + BIẾN THỂ SIZE/MÀU/TỒN KHO)
    // =========================================================================
    function loadStaffProducts() {
        const tbody = document.getElementById('staffProductTableBody');
        if (!tbody) return;

        const search = (document.getElementById('staffProductSearch')?.value || '').trim().toLowerCase();
        const products = S.getProducts().filter(
            (p) =>
                !search ||
                p.name.toLowerCase().includes(search) ||
                (p.code || '').toLowerCase().includes(search) ||
                (p.category || '').toLowerCase().includes(search)
        );

        if (products.length === 0) {
            tbody.innerHTML = '<tr><td colspan="7" class="p-6 text-center text-gray-500 text-sm">Không có sản phẩm nào.</td></tr>';
            return;
        }

        tbody.innerHTML = products
            .map((p) => {
                const totalStock = S.getProductTotalStock(p);
                const variantTags = (p.variants || [])
                    .map(
                        (v) =>
                            `<span class="inline-block text-xs px-2 py-0.5 rounded bg-gray-100 text-gray-700 mr-1 mb-1">
                                ${S.escapeHtml(v.size)}-${S.escapeHtml(v.color)}: <strong>${v.stock}</strong>
                            </span>`
                    )
                    .join('');

                return `
                    <tr class="border-b hover:bg-gray-50">
                        <td class="p-3 font-mono text-xs font-bold">${S.escapeHtml(p.code)}</td>
                        <td class="p-3">
                            <div class="flex items-center gap-3">
                                <img src="${S.escapeHtml(p.img)}" alt="${S.escapeHtml(p.name)}"
                                    onerror="this.onerror=null;this.src='${S.FALLBACK_IMG}'"
                                    class="w-11 h-11 rounded object-cover bg-gray-100 shrink-0">
                                <div>
                                    <div class="font-semibold text-sm text-gray-900">${S.escapeHtml(p.name)}</div>
                                    <div class="text-xs text-gray-500">${p.active !== false ? 'Đang bán' : 'Tạm ẩn'}</div>
                                </div>
                            </div>
                        </td>
                        <td class="p-3 text-sm">${S.escapeHtml(p.category)}</td>
                        <td class="p-3 text-sm font-semibold text-red-600">${S.formatCurrency(p.price)}</td>
                        <td class="p-3">${variantTags}</td>
                        <td class="p-3 text-center font-bold text-sm ${totalStock === 0 ? 'text-red-600' : 'text-green-700'}">${totalStock}</td>
                        <td class="p-3 whitespace-nowrap space-x-2">
                            <button type="button" onclick="openEditProductModal(${p.id})" class="text-blue-600 hover:text-blue-800 text-sm font-medium">Sửa</button>
                            <button type="button" onclick="deleteStaffProduct(${p.id})" class="text-red-500 hover:text-red-700 text-sm font-medium">Xóa</button>
                        </td>
                    </tr>
                `;
            })
            .join('');
    }

    function appendVariantRow(size = '', color = '', stock = 0) {
        const container = document.getElementById('variantRowsContainer');
        if (!container) return;
        const row = document.createElement('div');
        row.className = 'variant-row grid grid-cols-12 gap-2 items-center';
        row.innerHTML = `
            <input type="text" class="var-size col-span-4 border p-2 rounded text-sm" placeholder="Size (M, L...)" value="${S.escapeHtml(size)}" required>
            <input type="text" class="var-color col-span-4 border p-2 rounded text-sm" placeholder="Màu (Đen, Trắng...)" value="${S.escapeHtml(color)}" required>
            <input type="number" min="0" class="var-stock col-span-3 border p-2 rounded text-sm" placeholder="SL" value="${Number(stock) || 0}" required>
            <button type="button" onclick="removeVariantRow(this)" class="col-span-1 text-red-500 hover:text-red-700 font-bold text-center" title="Xóa dòng">&times;</button>
        `;
        container.appendChild(row);
    }

    function removeVariantRow(btn) {
        const container = document.getElementById('variantRowsContainer');
        if (!container) return;
        if (container.querySelectorAll('.variant-row').length <= 1) {
            showToast('Sản phẩm cần ít nhất 1 biến thể Size/Màu.', true);
            return;
        }
        btn.closest('.variant-row')?.remove();
    }

    function openAddProductModal() {
        const dialog = document.getElementById('productModal');
        const form = document.getElementById('productForm');
        if (!dialog || !form) return;

        form.reset();
        document.getElementById('productModalTitle').textContent = 'Thêm Sản phẩm mới';
        document.getElementById('productEditId').value = '';
        document.getElementById('prodCode').value = '';
        document.getElementById('prodActive').checked = true;
        document.getElementById('variantRowsContainer').innerHTML = '';
        appendVariantRow('M', 'Đen', 10);
        dialog.showModal();
    }

    function openEditProductModal(productId) {
        const product = S.getProducts().find((p) => p.id === Number(productId));
        const dialog = document.getElementById('productModal');
        if (!product || !dialog) return;

        document.getElementById('productModalTitle').textContent = `Sửa Sản phẩm: ${product.name}`;
        document.getElementById('productEditId').value = String(product.id);
        document.getElementById('prodCode').value = product.code || '';
        document.getElementById('prodName').value = product.name || '';
        document.getElementById('prodCategory').value = product.category || 'Áo thun';
        document.getElementById('prodPrice').value = String(product.price || 0);
        document.getElementById('prodImg').value = product.img || '';
        document.getElementById('prodDesc').value = product.description || '';
        document.getElementById('prodActive').checked = product.active !== false;

        const container = document.getElementById('variantRowsContainer');
        container.innerHTML = '';
        (product.variants || []).forEach((v) => appendVariantRow(v.size, v.color, v.stock));
        dialog.showModal();
    }

    function saveProductForm(event) {
        event.preventDefault();
        const editId = document.getElementById('productEditId').value;
        const isEdit = Boolean(editId);

        const variantRows = Array.from(document.querySelectorAll('#variantRowsContainer .variant-row'));
        const variants = variantRows.map((row) => ({
            size: row.querySelector('.var-size').value,
            color: row.querySelector('.var-color').value,
            stock: row.querySelector('.var-stock').value
        }));

        const res = S.upsertProduct(
            {
                id: editId ? Number(editId) : null,
                code: document.getElementById('prodCode').value,
                name: document.getElementById('prodName').value,
                category: document.getElementById('prodCategory').value,
                price: document.getElementById('prodPrice').value,
                img: document.getElementById('prodImg').value,
                description: document.getElementById('prodDesc').value,
                active: document.getElementById('prodActive').checked,
                variants
            },
            isEdit
        );

        if (!res.ok) {
            showToast(res.error, true);
            return;
        }

        document.getElementById('productModal')?.close();
        loadStaffProducts();
        showToast(isEdit ? 'Đã cập nhật sản phẩm!' : 'Đã thêm sản phẩm mới!');
    }

    function deleteStaffProduct(productId) {
        const product = S.getProducts().find((p) => p.id === Number(productId));
        if (!product) return;
        if (!confirm(`Bạn có chắc muốn xóa sản phẩm "${product.name}"?`)) return;

        const res = S.deleteProductById(productId);
        if (!res.ok) {
            showToast(res.error, true);
            return;
        }
        loadStaffProducts();
        showToast(`Đã xóa sản phẩm "${product.name}".`);
    }

    document.addEventListener('DOMContentLoaded', () => {
        document.getElementById('orderStatusFilter')?.addEventListener('change', loadOrders);
        document.getElementById('orderSearchInput')?.addEventListener('input', loadOrders);

        document.getElementById('invoiceFromDate')?.addEventListener('change', loadInvoices);
        document.getElementById('invoiceToDate')?.addEventListener('change', loadInvoices);
        document.getElementById('invoiceStatusFilter')?.addEventListener('change', loadInvoices);
        document.getElementById('invoiceSearchInput')?.addEventListener('input', loadInvoices);

        document.getElementById('reportFromDate')?.addEventListener('change', loadReport);
        document.getElementById('reportToDate')?.addEventListener('change', loadReport);

        document.getElementById('staffProductSearch')?.addEventListener('input', loadStaffProducts);
        document.getElementById('productForm')?.addEventListener('submit', saveProductForm);

        switchStaffTab('orders');
    });

    global.switchStaffTab = switchStaffTab;
    global.duyetDon = duyetDon;
    global.huyDon = huyDon;
    global.openInvoiceByOrderId = openInvoiceByOrderId;
    global.openInvoiceModal = openInvoiceModal;
    global.printCurrentInvoice = printCurrentInvoice;
    global.downloadInvoiceText = downloadInvoiceText;
    global.resetInvoiceFilter = resetInvoiceFilter;
    global.setReportQuickRange = setReportQuickRange;
    global.openAddProductModal = openAddProductModal;
    global.openEditProductModal = openEditProductModal;
    global.deleteStaffProduct = deleteStaffProduct;
    global.appendVariantRow = appendVariantRow;
    global.removeVariantRow = removeVariantRow;
})(window);
