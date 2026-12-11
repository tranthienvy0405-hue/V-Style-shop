package com.vstyleshop.dao;

import com.vstyleshop.config.DatabaseConnection;
import com.vstyleshop.model.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** DAO tổng hợp số liệu thống kê doanh thu, top bán chạy và cảnh báo sắp hết hàng (Nhánh 5). */
public class ThongKeDao {

    public ThongKeBanHang getSalesSummary() throws SQLException {
        ThongKeBanHang summary = new ThongKeBanHang();
        String orderSql = "SELECT COUNT(*) AS TongDH, "
                + "ISNULL(SUM(CASE WHEN TrangThai = N'Chờ duyệt' THEN 1 ELSE 0 END), 0) AS ChoDuyet, "
                + "ISNULL(SUM(CASE WHEN TrangThai = N'Đã duyệt' THEN 1 ELSE 0 END), 0) AS DaDuyet, "
                + "ISNULL(SUM(CASE WHEN TrangThai = N'Đã hủy' THEN 1 ELSE 0 END), 0) AS DaHuy "
                + "FROM DON_HANG";
        String invoiceSql = "SELECT "
                + "COUNT(DISTINCT CASE WHEN hd.TrangThai = N'Hợp lệ' THEN hd.MaHD END) AS HdHopLe, "
                + "COUNT(DISTINCT CASE WHEN hd.TrangThai = N'Đã hủy' THEN hd.MaHD END) AS HdDaHuy, "
                + "ISNULL(SUM(CASE WHEN hd.TrangThai = N'Hợp lệ' THEN ct.SoLuong ELSE 0 END), 0) AS TongSL, "
                + "ISNULL(SUM(CASE WHEN hd.TrangThai = N'Hợp lệ' "
                + "     THEN CAST(ct.SoLuong AS BIGINT) * CAST(ct.DonGiaBan AS BIGINT) ELSE 0 END), 0) AS DoanhThu "
                + "FROM HOA_DON_BAN hd JOIN CT_DON_HANG ct ON hd.MaDH = ct.MaDH";

        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(orderSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    summary.setTongDonHang(rs.getInt("TongDH"));
                    summary.setDonChoDuyet(rs.getInt("ChoDuyet"));
                    summary.setDonDaDuyet(rs.getInt("DaDuyet"));
                    summary.setDonDaHuy(rs.getInt("DaHuy"));
                }
            }
            try (PreparedStatement ps = conn.prepareStatement(invoiceSql);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    summary.setSoHoaDonHopLe(rs.getInt("HdHopLe"));
                    summary.setSoHoaDonDaHuy(rs.getInt("HdDaHuy"));
                    summary.setTongSanPhamDaBan(rs.getInt("TongSL"));
                    summary.setTongDoanhThu(rs.getLong("DoanhThu"));
                }
            }
        }
        return summary;
    }

    public List<TopSanPhamBanChay> getTopSellingProducts(int limit) throws SQLException {
        String sql = "SELECT TOP (?) sp.MaSP, sp.MaCode, sp.TenSP, lsp.TenLoai, "
                + "SUM(ct.SoLuong) AS TongSL, "
                + "SUM(CAST(ct.SoLuong AS BIGINT) * CAST(ct.DonGiaBan AS BIGINT)) AS DoanhThu "
                + "FROM HOA_DON_BAN hd "
                + "JOIN CT_DON_HANG ct ON hd.MaDH = ct.MaDH "
                + "JOIN CHI_TIET_SAN_PHAM ctsp ON ct.MaCTSP = ctsp.MaCTSP "
                + "JOIN SAN_PHAM sp ON ctsp.MaSP = sp.MaSP "
                + "JOIN LOAI_SAN_PHAM lsp ON sp.MaLoai = lsp.MaLoai "
                + "WHERE hd.TrangThai = N'Hợp lệ' "
                + "GROUP BY sp.MaSP, sp.MaCode, sp.TenSP, lsp.TenLoai "
                + "ORDER BY TongSL DESC, DoanhThu DESC, sp.MaCode ASC";
        List<TopSanPhamBanChay> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new TopSanPhamBanChay(
                            rs.getInt("MaSP"),
                            rs.getString("MaCode"),
                            rs.getString("TenSP"),
                            rs.getString("TenLoai"),
                            rs.getInt("TongSL"),
                            rs.getLong("DoanhThu")
                    ));
                }
            }
        }
        return list;
    }

    public List<SanPhamSapHet> getLowStockVariants(int threshold) throws SQLException {
        String sql = "SELECT ctsp.MaCTSP, sp.MaCode, sp.TenSP, lsp.TenLoai, ctsp.KichCo, ctsp.MauSac, ctsp.SoLuongTon "
                + "FROM CHI_TIET_SAN_PHAM ctsp "
                + "JOIN SAN_PHAM sp ON ctsp.MaSP = sp.MaSP "
                + "JOIN LOAI_SAN_PHAM lsp ON sp.MaLoai = lsp.MaLoai "
                + "WHERE sp.TrangThai = 1 AND ctsp.SoLuongTon <= ? "
                + "ORDER BY ctsp.SoLuongTon ASC, sp.MaCode ASC, ctsp.MaCTSP ASC";
        List<SanPhamSapHet> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, threshold);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new SanPhamSapHet(
                            rs.getInt("MaCTSP"),
                            rs.getString("MaCode"),
                            rs.getString("TenSP"),
                            rs.getString("TenLoai"),
                            rs.getString("KichCo"),
                            rs.getString("MauSac"),
                            rs.getInt("SoLuongTon")
                    ));
                }
            }
        }
        return list;
    }
}
