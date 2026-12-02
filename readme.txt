================================================================================
THÔNG TIN NHÓM THỰC HIỆN ĐỒ ÁN MÔN HỌC
================================================================================
Trường       : Trường Đại học Sài Gòn - Khoa Công nghệ Thông tin
Học phần     : Phân tích thiết kế hệ thống thông tin (841048)
Giảng viên   : TS. Lê Nhị Lãm Thúy
Nhóm         : Nhóm 2
Tên đề tài   : Hệ thống Quản lý Bán Quần Áo (V-Style Shop) - Phần A (Mua hàng)
Repository   : https://github.com/tranthienvy0405-hue/V-Style-shop

--------------------------------------------------------------------------------
DANH SÁCH THÀNH VIÊN NHÓM 2 (5 SINH VIÊN)
--------------------------------------------------------------------------------
1. 3124410092 - Hàn Minh Hiếu  - Lớp DCT1245
2. 3125410147 - Nguyễn Văn Quý - Lớp DCT1253
3. 3125410149 - Lý Tú Quỳnh    - Lớp DCT1252
4. 3125410212 - Bùi Hùng Vỹ    - Lớp DCT1251
5. 3125410213 - Trần Thiện Vỹ  - Lớp DCT1252

--------------------------------------------------------------------------------
TÀI KHOẢN DÙNG THỬ MẶC ĐỊNH (MẬT KHẨU CHUNG: 123456)
--------------------------------------------------------------------------------
- Admin (cửa sổ AdminMain)     : admin / 123456
- Nhân viên bán hàng (ShopMain): nv_quynh / 123456
                                 nv_vy / 123456
- Khách hàng (ShopMain)        : kh_an / 123456
                                 kh_binh / 123456
                                 kh_chi / 123456

--------------------------------------------------------------------------------
HƯỚNG DẪN CÀI ĐẶT & CHẠY CHƯƠNG TRÌNH (JAVA 21 + MAVEN + SQL SERVER)
--------------------------------------------------------------------------------
1. Yêu cầu môi trường:
   - JDK 21 (Eclipse Temurin / OpenJDK 21+)
   - Apache Maven 3.9+
   - Microsoft SQL Server (bật TCP/IP cổng 1433, Mixed Mode Authentication)

2. Khởi tạo Cơ sở dữ liệu (trên SSMS hoặc sqlcmd):
   - Chạy file: database/vstyle_shop.sql        -> tạo CSDL VStyleShop (8 bảng + dữ liệu mẫu)
   - Chạy file: database/create_app_login.sql   -> tạo SQL login vstyle_app (mật khẩu VStyle@2026)

3. Cấu hình kết nối cục bộ:
   - Sao chép db.properties.example thành db.properties (nằm trong .gitignore)
     và chỉnh sửa nếu SQL Server trên máy dùng cổng/tài khoản khác.

4. Khởi chạy 2 cửa sổ tách biệt (double-click hoặc chạy trong CMD/PowerShell):
   - Cửa sổ Quản trị (Admin - II.2)     : run-admin.cmd  (class com.vstyleshop.ui.AdminMain)
   - Cửa sổ Khách hàng & Nhân viên (A3/A4): run-shop.cmd   (class com.vstyleshop.ui.ShopMain)

   * Hóa đơn in ra file UTF-8 (.txt) được lưu tại thư mục: invoices/

5. Chạy bộ kiểm thử tích hợp JUnit 5 (tùy chọn):
   - Tạo thêm database VStyleShopTest từ database/vstyle_shop.sql
   - Chạy lại database/create_app_login.sql để cấp quyền cho vstyle_app trên VStyleShopTest
   - Chạy lệnh: mvn test
================================================================================
