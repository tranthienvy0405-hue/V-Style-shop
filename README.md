# V-Style Shop — Hệ thống Quản lý Bán Quần Áo (Phần A)

> Đồ án **Phân tích Thiết kế Hệ thống Thông tin (`841048`)** — **Nhóm 2**

## 1. Kiến trúc & Công nghệ
- **Ngôn ngữ:** Java (`OpenJDK 21` + `Apache Maven 3.9+`) — Console CLI UTF-8
- **CSDL:** Microsoft SQL Server (`8` bảng chuẩn 3NF trong `database/vstyle_shop.sql`) kết nối qua `mssql-jdbc`
- **Tách biệt giao diện Admin (`II.2`):**
  - `com.vstyleshop.ui.AdminMain` (`run-admin.cmd`): Cửa sổ riêng chỉ cho phép `Admin` đăng nhập để Thêm, Sửa, Xóa, Phân quyền / Khóa-Mở người dùng.
  - `com.vstyleshop.ui.ShopMain` (`run-shop.cmd`): Cửa sổ riêng cho **Người mua hàng (`A3`)** và **Nhân viên bán hàng (`A4`)**.

## 2. Hướng dẫn cài đặt & chạy trên máy mới
1. **Nạp CSDL trên SQL Server (SSMS hoặc `sqlcmd`):**
   - Chạy `database/vstyle_shop.sql` để tạo database `VStyleShop` (`8` bảng + dữ liệu mẫu).
   - Chạy `database/create_app_login.sql` để tạo SQL login `vstyle_app` (mật khẩu mặc định `VStyle@2026`, tắt `AUTO_CLOSE`).
   - Mở **SQL Server Configuration Manager** -> bật **TCP/IP**, gán cổng **1433** (`IPAll`), bật Mixed Mode và Restart dịch vụ SQL Server.
2. **Cấu hình kết nối cục bộ:**
   - Sao chép `db.properties.example` thành `db.properties` (`Copy-Item db.properties.example db.properties`) và điều chỉnh nếu dùng cổng/tài khoản SQL khác *(file `db.properties` nằm trong `.gitignore`, không bị đẩy lên Git)*.
3. **Biên dịch & chạy thử 2 cửa sổ tách biệt:**
   - Mở cửa sổ Admin: chạy `run-admin.cmd` *(hoặc chạy `com.vstyleshop.ui.AdminMain` trong IDE)*
   - Mở cửa sổ Bán/Mua hàng: chạy `run-shop.cmd` *(hoặc chạy `com.vstyleshop.ui.ShopMain` trong IDE)*
   - Hóa đơn xuất ra file UTF-8 lưu tại thư mục `invoices/`.
4. **Chạy kiểm thử tích hợp JUnit 5:**
   - Tạo bản sao `VStyleShopTest` từ `vstyle_shop.sql`, chạy lại `database/create_app_login.sql`, rồi chạy `mvn test`.
5. **Sơ đồ phân tích thiết kế:**
   - File nguồn Draw.io (`9` trang: BFD, Ngữ cảnh, DFD 0/1, ERD Peter Chen) lưu tại `diagrams/vstyle_shop_phan_a.drawio`.

## 3. Tài khoản demo
- **Admin (`AdminMain`):** `admin` / `123456`
- **Nhân viên bán hàng (`ShopMain`):** `nv_quynh` / `123456`, `nv_vy` / `123456`
- **Khách hàng (`ShopMain`):** `kh_an` / `123456`, `kh_binh` / `123456`, `kh_chi` / `123456`
