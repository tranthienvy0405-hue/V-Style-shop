// Khởi tạo dữ liệu đơn hàng mẫu (để test giao diện)
if (!localStorage.getItem('db_orders')) {
    localStorage.setItem('db_orders', JSON.stringify([
        { orderId: 101, productName: 'Áo thun Cổ Tròn Basic', productId: 1, qty: 2, status: 'Chờ duyệt', customer: 'Nguyễn Văn A' },
        { orderId: 102, productName: 'Quần Jean Ống Suông', productId: 2, qty: 1, status: 'Đã duyệt', customer: 'Trần Thị B' }
    ]));
}

// Khởi tạo kho ảo cho sản phẩm (chỉ để demo trừ kho)
if (!localStorage.getItem('db_products')) {
    localStorage.setItem('db_products', JSON.stringify([
        { id: 1, name: "Áo Thun Cổ Tròn Basic", stock: 10 },
        { id: 2, name: "Quần Jean Ống Suông", stock: 5 },
        { id: 3, name: "Áo Sơ Mi Nam Tay Dài", stock: 20 },
        { id: 4, name: "Áo Khoác Bomber", stock: 15 }
    ]));
}

// Render danh sách đơn hàng (Tương thích với HTML Grid thay vì Table cũ)
function loadOrders() {
    const orders = JSON.parse(localStorage.getItem('db_orders')) || [];
    const orderList = document.getElementById('orderList');
    if (!orderList) return;

    orderList.innerHTML = '';
    
    orders.forEach(o => {
        // Cấu hình CSS theo trạng thái bằng Tailwind
        let borderClass = 'border-yellow-400';
        let textClass = 'text-yellow-600';
        
        if (o.status === 'Đã duyệt') {
            borderClass = 'border-green-500';
            textClass = 'text-green-600';
        }
        if (o.status === 'Đã hủy') {
            borderClass = 'border-red-500';
            textClass = 'text-red-600';
        }
        
        // Nút thao tác
        let actionButtons = '';
        if(o.status === 'Chờ duyệt') {
            actionButtons = `
                <button class="bg-green-500 hover:bg-green-600 text-white px-3 py-1 rounded transition-colors" onclick="duyetDon(${o.orderId}, ${o.productId}, ${o.qty})">Duyệt</button>
                <button class="bg-red-500 hover:bg-red-600 text-white px-3 py-1 rounded transition-colors" onclick="huyDon(${o.orderId})">Hủy</button>
            `;
        } else {
            actionButtons = `<span class="text-sm text-gray-400 italic">Không thể thao tác</span>`;
        }

        orderList.innerHTML += `
            <div class="bg-white p-4 shadow rounded flex justify-between items-center border-l-4 ${borderClass} transition-all">
                <div>
                    <h3 class="font-bold">Mã Đơn: DH-0${o.orderId}</h3>
                    <p class="text-sm text-gray-600 mt-1">Khách hàng: <strong>${o.customer}</strong> | Sản phẩm: ${o.productName} x${o.qty}</p>
                    <p class="text-sm font-semibold mt-1 ${textClass}">Trạng thái: ${o.status}</p>
                </div>
                <div class="space-x-2">
                    ${actionButtons}
                </div>
            </div>
        `;
    });
}

// Logic Duyệt đơn & Trừ Tồn Kho
function duyetDon(orderId, productId, qtyMua) {
    let products = JSON.parse(localStorage.getItem('db_products')) || [];
    let orders = JSON.parse(localStorage.getItem('db_orders')) || [];

    let productIndex = products.findIndex(p => p.id === productId);
    
    if (productIndex !== -1) {
        if (products[productIndex].stock >= qtyMua) {
            products[productIndex].stock -= qtyMua;
            localStorage.setItem('db_products', JSON.stringify(products));
        } else {
            alert('Lỗi: Kho không còn đủ số lượng để duyệt!');
            return;
        }
    }

    let orderIndex = orders.findIndex(o => o.orderId === orderId);
    if(orderIndex !== -1) {
        orders[orderIndex].status = 'Đã duyệt';
        localStorage.setItem('db_orders', JSON.stringify(orders));
        
        alert(`Đã duyệt đơn DH-0${orderId}. Kho đã trừ tự động!`);
        loadOrders();
    }
}

// Logic Hủy đơn
function huyDon(orderId) {
    if(confirm('Bạn có chắc chắn muốn hủy đơn này?')) {
        let orders = JSON.parse(localStorage.getItem('db_orders')) || [];
        let orderIndex = orders.findIndex(o => o.orderId === orderId);
        
        if (orderIndex !== -1) {
            orders[orderIndex].status = 'Đã hủy';
            localStorage.setItem('db_orders', JSON.stringify(orders));
            
            alert(`Đã hủy đơn DH-0${orderId}!`);
            loadOrders();
        }
    }
}

// Chạy hàm khi load trang
document.addEventListener('DOMContentLoaded', loadOrders);
