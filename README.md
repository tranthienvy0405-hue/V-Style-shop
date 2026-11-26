# V-Style Shop — Hệ thống Quản lý Bán Quần Áo (Phần A)

Đồ án học phần **Phân tích Thiết kế Hệ thống Thông tin (`841048`)** — Khoa Công nghệ Thông tin, Trường Đại học Sài Gòn.  
**Giảng viên hướng dẫn:** TS. Lê Nhị Lãm Thúy  
**Phạm vi đề tài:** Nhóm 2 — **Phần A (Mua hàng & Bán hàng)**

---

## Thành viên Nhóm 2

| STT | MSSV | Họ và tên | Lớp | Ghi chú |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `3124410092` | Hàn Minh Hiếu | `DCT1245` | |
| 2 | `3125410147` | Nguyễn Văn Quý | `DCT1253` | |
| 3 | `3125410149` | Lý Tú Quỳnh | `DCT1252` | |
| 4 | `3125410212` | Bùi Hùng Vỹ | `DCT1251` | |
| 5 | `3125410213` | Trần Thiện Vỹ | `DCT1252` | Chủ repo GitHub |

---

## Chức năng chính (theo yêu cầu Phần A)

1. **Giao diện Admin tách biệt ([admin.html](admin.html)):**
   - Tách riêng hoàn toàn khỏi giao diện nhân viên bán hàng/kho.
   - Quản lý tài khoản người dùng: **Thêm, Sửa thông tin, Xóa, Phân quyền** (`Admin`, `Nhân viên bán hàng`, `Khách hàng`), Khóa/Mở tài khoản (có bảo vệ chống tự xóa/hạ quyền Admin hiện tại và Admin hoạt động cuối cùng).
2. **Người mua hàng — Phần A3 ([index.html](index.html)):**
   - Xem thông tin quần áo kèm tổng số lượng và tồn kho từng biến thể `(Size, Màu)`.
   - Tìm kiếm theo tên/mã; lọc theo loại sản phẩm, khoảng giá bán, sắp xếp.
   - Chọn Size/Màu/Số lượng vào giỏ hàng, đặt hàng (`Chờ duyệt`), xem lịch sử đơn hàng cá nhân và đăng ký tài khoản khách hàng mới tại [login.html](login.html).
3. **Nhân viên bán hàng — Phần A4 ([staff.html](staff.html)):**
   - **Duyệt đơn hàng:** Kiểm tra đủ tồn kho theo biến thể, tự động trừ tồn kho và lập hóa đơn bán hàng.
   - **Hủy đơn hàng:** Hoàn trả số lượng sản phẩm về kho nếu đơn đã từng duyệt và cập nhật trạng thái hóa đơn tương ứng.
   - **Hóa đơn bán hàng:** Xem danh sách hóa đơn lọc theo khoảng thời gian tùy chọn, in hóa đơn trực tiếp và tải file lưu trữ `.txt`.
   - **Thống kê & Báo cáo:** Tổng doanh thu, số hóa đơn hợp lệ/đã hủy, top sản phẩm bán chạy, sản phẩm sắp hết hàng.
   - **Quản lý sản phẩm:** Thêm, Xóa, Sửa sản phẩm và các biến thể `(Size, Màu, Số lượng tồn)`.

---

## Tài khoản dùng thử mặc định (Demo)

| Vai trò | Tên đăng nhập | Mật khẩu | Trang truy cập |
| :--- | :--- | :--- | :--- |
| **Admin** | `admin` | `123` | `admin.html` |
| **Nhân viên bán hàng** | `staff` | `123` | `staff.html` |
| **Khách hàng** | `khachhang` | `123` | `index.html` |

---

## Cấu trúc mã nguồn hiện tại (Front-end)

```text
V-Style-shop/
├── index.html          # Trang cửa hàng & mua hàng (Phần A3)
├── login.html          # Trang đăng nhập / đăng ký khách hàng
├── admin.html          # Trang quản trị người dùng tách biệt (Phần II.2)
├── staff.html          # Trang nhân viên bán hàng (Phần A4)
├── Front-end/
│   ├── css/style.css   # Giao diện & định dạng in hóa đơn (@media print)
│   └── js/
│       ├── store.js    # Lớp dữ liệu & nghiệp vụ dùng chung (localStorage demo)
│       ├── auth.js     # Đăng nhập, đăng ký, kiểm tra phân quyền trang
│       ├── shop.js     # Xử lý luồng người mua hàng (A3)
│       ├── admin.js    # Xử lý luồng Admin CRUD & phân quyền
│       └── staff.js    # Xử lý 4 tab nhân viên bán hàng (A4)
├── README.md
└── readme.txt
```

> **Lưu ý phát triển:** Phiên bản hiện tại trên nhánh này hoàn thiện toàn bộ **Front-end + luồng nghiệp vụ** chạy qua `localStorage`. Phần **Backend (Node.js/Express) + CSDL MySQL (`Script SQL`)** đang được nhóm tiếp tục hoàn thiện và tích hợp ở giai đoạn kế tiếp.

## Cách chạy nhanh Front-end

Mở thư mục gốc `V-Style-shop` bằng một máy chủ HTTP tĩnh (ví dụ **Live Server** trong VS Code hoặc một trong hai lệnh sau):

```bash
# Cách 1: Python
python -m http.server 8080

# Cách 2: Node.js
npx serve .
```

Sau đó mở trình duyệt tại `http://localhost:8080/index.html` (hoặc `login.html`).
