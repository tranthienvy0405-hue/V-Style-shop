package com.vstyleshop;

import com.vstyleshop.config.DatabaseConnection;
import com.vstyleshop.config.DbConfig;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/** Tiện ích test thiết lập kết nối DB test tách riêng (VStyleShopTest) và nạp lại dữ liệu chuẩn trước mỗi test. */
public final class TestDbSupport {
    private TestDbSupport() {
    }

    public static void useTestDatabase() {
        DbConfig def = DbConfig.loadDefault();
        String testDb = System.getProperty("vstyle.test.db", "VStyleShopTest");
        if (!testDb.toLowerCase().endsWith("test")) {
            throw new IllegalStateException("Tu choi chay test tren DB khong phai test: " + testDb);
        }
        DbConfig testCfg = new DbConfig(
                def.getHost(),
                def.getPort(),
                testDb,
                def.getUser(),
                def.getPassword(),
                def.isEncrypt(),
                def.isTrustServerCertificate()
        );
        DatabaseConnection.setConfig(testCfg);
    }

    public static void resetSeedData() throws SQLException {
        useTestDatabase();
        String curDb = DatabaseConnection.getConfig().getDbName();
        if (!curDb.toLowerCase().endsWith("test")) {
            throw new IllegalStateException("Chi duoc reset DB test: " + curDb);
        }
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement()) {
            conn.setAutoCommit(false);
            try {
                st.executeUpdate("DELETE FROM HOA_DON_BAN");
                st.executeUpdate("DELETE FROM CT_DON_HANG");
                st.executeUpdate("DELETE FROM DON_HANG");
                st.executeUpdate("DELETE FROM CHI_TIET_SAN_PHAM");
                st.executeUpdate("DELETE FROM SAN_PHAM");
                st.executeUpdate("DELETE FROM LOAI_SAN_PHAM");
                st.executeUpdate("DELETE FROM NGUOI_DUNG");
                st.executeUpdate("DELETE FROM VAI_TRO");

                st.executeUpdate("INSERT INTO VAI_TRO (MaVaiTro, TenVaiTro) VALUES "
                        + "(1, N'Admin'), (2, N'Nhân viên bán hàng'), (3, N'Khách hàng')");

                st.executeUpdate("SET IDENTITY_INSERT NGUOI_DUNG ON");
                st.executeUpdate("""
                        INSERT INTO NGUOI_DUNG (MaND, TenDangNhap, MatKhau, HoTen, SDT, Email, DiaChi, MaVaiTro, TrangThai) VALUES
                        (1, 'admin', '123456', N'Hàn Minh Hiếu', '0901000001', 'admin@vstyle.vn', N'273 An Dương Vương, Q.5, TP.HCM', 1, 1),
                        (2, 'nv_quynh', '123456', N'Lý Tú Quỳnh', '0901000002', 'quynh@vstyle.vn', N'105 Nguyễn Trãi, Q.5, TP.HCM', 2, 1),
                        (3, 'nv_vy', '123456', N'Trần Thiện Vỹ', '0901000003', 'vy@vstyle.vn', N'42 Lê Hồng Phong, Q.10, TP.HCM', 2, 1),
                        (4, 'kh_an', '123456', N'Nguyễn Minh An', '0912345001', 'an.nm@gmail.com', N'18 Võ Văn Ngân, Thủ Đức, TP.HCM', 3, 1),
                        (5, 'kh_binh', '123456', N'Lê Thanh Bình', '0912345002', 'binh.lt@gmail.com', N'90 Phan Xích Long, Phú Nhuận', 3, 1),
                        (6, 'kh_chi', '123456', N'Phạm Ngọc Chi', '0912345003', 'chi.pn@gmail.com', N'120 Cách Mạng Tháng 8, Q.3', 3, 1)
                        """);
                st.executeUpdate("SET IDENTITY_INSERT NGUOI_DUNG OFF");

                st.executeUpdate("SET IDENTITY_INSERT LOAI_SAN_PHAM ON");
                st.executeUpdate("""
                        INSERT INTO LOAI_SAN_PHAM (MaLoai, TenLoai) VALUES
                        (1, N'Áo thun'), (2, N'Áo sơ mi'), (3, N'Quần dài'), (4, N'Áo khoác')
                        """);
                st.executeUpdate("SET IDENTITY_INSERT LOAI_SAN_PHAM OFF");

                st.executeUpdate("SET IDENTITY_INSERT SAN_PHAM ON");
                st.executeUpdate("""
                        INSERT INTO SAN_PHAM (MaSP, MaCode, TenSP, MaLoai, GiaBan, MoTa, TrangThai) VALUES
                        (1, 'SP001', N'Áo Thun Cổ Tròn Basic', 1, 189000, N'Cotton 100%', 1),
                        (2, 'SP002', N'Áo Polo Classic Pique', 1, 299000, N'Vải cá sấu', 1),
                        (3, 'SP003', N'Áo Sơ Mi Oxford Dài Tay', 2, 359000, N'Vải Oxford', 1),
                        (4, 'SP004', N'Quần Jeans Slimfit', 3, 489000, N'Denim co giãn', 1),
                        (5, 'SP005', N'Quần Tây Công Sở', 3, 429000, N'Vải tuyết mưa', 1),
                        (6, 'SP006', N'Áo Khoác Bomber Dù', 4, 599000, N'Vải dù 2 lớp', 1)
                        """);
                st.executeUpdate("SET IDENTITY_INSERT SAN_PHAM OFF");

                st.executeUpdate("SET IDENTITY_INSERT CHI_TIET_SAN_PHAM ON");
                st.executeUpdate("""
                        INSERT INTO CHI_TIET_SAN_PHAM (MaCTSP, MaSP, KichCo, MauSac, SoLuongTon) VALUES
                        (1, 1, 'M', N'Trắng', 25),
                        (2, 1, 'L', N'Đen', 18),
                        (3, 1, 'XL', N'Xám', 3),
                        (4, 2, 'M', N'Xanh Navy', 15),
                        (5, 2, 'L', N'Đen', 2),
                        (6, 2, 'XL', N'Trắng', 12),
                        (7, 3, 'M', N'Trắng', 20),
                        (8, 3, 'L', N'Xanh Nhạt', 14),
                        (9, 4, 'L', N'Xanh Đậm', 16),
                        (10, 4, 'XL', N'Đen', 9),
                        (11, 5, 'M', N'Đen', 11),
                        (12, 5, 'L', N'Xám Đậm', 0),
                        (13, 6, 'L', N'Đen', 10),
                        (14, 6, 'XL', N'Rêu', 7)
                        """);
                st.executeUpdate("SET IDENTITY_INSERT CHI_TIET_SAN_PHAM OFF");

                st.executeUpdate("SET IDENTITY_INSERT DON_HANG ON");
                st.executeUpdate("""
                        INSERT INTO DON_HANG (MaDH, MaCode, MaKH, TenNguoiNhan, SDT, DiaChiGiao, PhuongThucTT, TrangThaiThanhToan, NgayThanhToan, GhiChu, TrangThai, NgayDat, MaNVXuLy, NgayDuyet, NgayHuy, LyDoHuy) VALUES
                        (1, 'DH001', 4, N'Nguyễn Minh An', '0912345001', N'18 Võ Văn Ngân, Thủ Đức, TP.HCM', N'Chuyển khoản', N'Đã thanh toán', '2026-11-10 09:30:00', N'Giao giờ hành chính', N'Đã duyệt', '2026-11-10 09:20:00', 2, '2026-11-10 10:15:00', NULL, NULL),
                        (2, 'DH002', 5, N'Lê Thanh Bình', '0912345002', N'90 Phan Xích Long, Phú Nhuận', N'COD', N'Đã thanh toán', '2026-11-20 14:00:00', NULL, N'Đã duyệt', '2026-11-18 14:10:00', 2, '2026-11-18 15:20:00', NULL, NULL),
                        (3, 'DH003', 6, N'Phạm Ngọc Chi', '0912345003', N'120 Cách Mạng Tháng 8, Q.3', N'Chuyển khoản', N'Đã hoàn tiền', '2026-11-22 08:40:00', N'Khách cần gấp', N'Đã hủy', '2026-11-22 08:35:00', 3, '2026-11-22 09:05:00', '2026-11-23 14:30:00', N'Khách đổi ý xin hủy sau khi đã duyệt đơn'),
                        (4, 'DH004', 4, N'Nguyễn Minh An', '0912345001', N'18 Võ Văn Ngân, Thủ Đức, TP.HCM', N'COD', N'Chưa thanh toán', NULL, NULL, N'Đã hủy', '2026-11-25 11:00:00', 3, NULL, '2026-11-25 11:30:00', N'Khách đặt nhầm size trước khi duyệt'),
                        (5, 'DH005', 5, N'Lê Thanh Bình', '0912345002', N'90 Phan Xích Long, Phú Nhuận', N'COD', N'Chưa thanh toán', NULL, N'Gọi trước khi giao', N'Chờ duyệt', '2026-11-30 16:00:00', NULL, NULL, NULL, NULL),
                        (6, 'DH006', 6, N'Phạm Ngọc Chi', '0912345003', N'120 Cách Mạng Tháng 8, Q.3', N'COD', N'Chưa thanh toán', NULL, NULL, N'Đã duyệt', '2026-11-28 16:15:00', 3, '2026-11-28 16:45:00', NULL, NULL)
                        """);
                st.executeUpdate("SET IDENTITY_INSERT DON_HANG OFF");

                st.executeUpdate("SET IDENTITY_INSERT CT_DON_HANG ON");
                st.executeUpdate("""
                        INSERT INTO CT_DON_HANG (MaCTDH, MaDH, MaCTSP, SoLuong, DonGiaBan) VALUES
                        (1, 1, 1, 2, 189000),
                        (2, 1, 4, 1, 299000),
                        (3, 2, 7, 1, 359000),
                        (4, 2, 9, 1, 489000),
                        (5, 3, 13, 1, 599000),
                        (6, 4, 2, 2, 189000),
                        (7, 5, 5, 1, 299000),
                        (8, 5, 11, 1, 429000),
                        (9, 6, 8, 2, 359000),
                        (10, 6, 14, 1, 599000)
                        """);
                st.executeUpdate("SET IDENTITY_INSERT CT_DON_HANG OFF");

                st.executeUpdate("SET IDENTITY_INSERT HOA_DON_BAN ON");
                st.executeUpdate("""
                        INSERT INTO HOA_DON_BAN (MaHD, MaCode, MaDH, MaNV, NgayLap, TrangThai, NgayHuy) VALUES
                        (1, 'HD001', 1, 2, '2026-11-10 10:15:00', N'Hợp lệ', NULL),
                        (2, 'HD002', 2, 2, '2026-11-18 15:20:00', N'Hợp lệ', NULL),
                        (3, 'HD003', 3, 3, '2026-11-22 09:05:00', N'Đã hủy', '2026-11-23 14:30:00'),
                        (4, 'HD004', 6, 3, '2026-11-28 16:45:00', N'Hợp lệ', NULL)
                        """);
                st.executeUpdate("SET IDENTITY_INSERT HOA_DON_BAN OFF");

                for (String tbl : new String[]{
                        "NGUOI_DUNG", "LOAI_SAN_PHAM", "SAN_PHAM",
                        "CHI_TIET_SAN_PHAM", "DON_HANG", "CT_DON_HANG", "HOA_DON_BAN"
                }) {
                    st.execute("DBCC CHECKIDENT ('" + tbl + "', RESEED)");
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }
}
