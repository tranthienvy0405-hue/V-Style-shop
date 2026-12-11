package com.vstyleshop.dao;

import com.vstyleshop.config.DatabaseConnection;
import com.vstyleshop.model.CtDonHang;
import com.vstyleshop.model.HoaDonBan;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/** DAO truy xuất và lập mới HOA_DON_BAN bằng PreparedStatement. */
public class HoaDonDao {
    private static final String BASE_SELECT =
            "SELECT hd.MaHD, hd.MaCode, hd.MaDH, dh.MaCode AS MaCodeDonHang, "
            + "hd.MaNV, nv.HoTen AS TenNhanVien, kh.HoTen AS TenKhachHang, "
            + "dh.TenNguoiNhan, dh.SDT AS SDTNguoiNhan, dh.DiaChiGiao, dh.PhuongThucTT, "
            + "hd.NgayLap, hd.TrangThai, hd.NgayHuy "
            + "FROM HOA_DON_BAN hd "
            + "JOIN DON_HANG dh ON hd.MaDH = dh.MaDH "
            + "JOIN NGUOI_DUNG nv ON hd.MaNV = nv.MaND "
            + "JOIN NGUOI_DUNG kh ON dh.MaKH = kh.MaND ";

    public HoaDonBan insertInvoiceInTx(Connection conn, int maDH, int maNV, LocalDateTime ngayLap) throws SQLException {
        String tempCode = "T" + System.nanoTime();
        String sql = "INSERT INTO HOA_DON_BAN (MaCode, MaDH, MaNV, NgayLap, TrangThai, NgayHuy) "
                + "VALUES (?, ?, ?, ?, ?, NULL)";
        int maHD;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, tempCode);
            ps.setInt(2, maDH);
            ps.setInt(3, maNV);
            ps.setTimestamp(4, Timestamp.valueOf(ngayLap));
            ps.setString(5, HoaDonBan.TRANG_THAI_HOP_LE);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Khong lay duoc MaHD sau khi lap hoa don.");
                }
                maHD = keys.getInt(1);
            }
        }
        String finalCode = allocateUniqueInvoiceCode(conn, maHD);
        try (PreparedStatement upd = conn.prepareStatement("UPDATE HOA_DON_BAN SET MaCode = ? WHERE MaHD = ?")) {
            upd.setString(1, finalCode);
            upd.setInt(2, maHD);
            upd.executeUpdate();
        }
        return findByCodeOrOrderCode(conn, finalCode).orElseThrow();
    }

    public void cancelInvoiceByOrderIdInTx(Connection conn, int maDH, LocalDateTime ngayHuy) throws SQLException {
        String sql = "UPDATE HOA_DON_BAN SET TrangThai = ?, NgayHuy = ? WHERE MaDH = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, HoaDonBan.TRANG_THAI_DA_HUY);
            ps.setTimestamp(2, Timestamp.valueOf(ngayHuy));
            ps.setInt(3, maDH);
            ps.executeUpdate();
        }
    }

    public Optional<HoaDonBan> findByCodeOrOrderCode(String code) throws SQLException {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        try (Connection conn = DatabaseConnection.getConnection()) {
            return findByCodeOrOrderCode(conn, code.trim());
        }
    }

    public List<HoaDonBan> findByDateRange(LocalDate fromDate, LocalDate toDate) throws SQLException {
        String sql = BASE_SELECT + "WHERE hd.NgayLap >= ? AND hd.NgayLap < ? ORDER BY hd.NgayLap ASC, hd.MaHD ASC";
        List<HoaDonBan> list = new ArrayList<>();
        List<Integer> orderIds = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(fromDate.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(toDate.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    HoaDonBan hd = mapRow(rs);
                    list.add(hd);
                    orderIds.add(hd.getMaDH());
                }
            }
            Map<Integer, List<CtDonHang>> items = DonHangDao.findItemsByOrderIds(conn, orderIds);
            for (HoaDonBan hd : list) {
                hd.setChiTietList(items.getOrDefault(hd.getMaDH(), List.of()));
            }
        }
        return list;
    }

    private Optional<HoaDonBan> findByCodeOrOrderCode(Connection conn, String trimmed) throws SQLException {
        String sql = BASE_SELECT + "WHERE hd.MaCode = ? OR dh.MaCode = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trimmed);
            ps.setString(2, trimmed);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    HoaDonBan hd = mapRow(rs);
                    hd.setChiTietList(DonHangDao.findItemsByOrderId(conn, hd.getMaDH()));
                    return Optional.of(hd);
                }
            }
        }
        return Optional.empty();
    }

    private String allocateUniqueInvoiceCode(Connection conn, int seedNum) throws SQLException {
        int n = seedNum;
        while (true) {
            String candidate = String.format("HD%03d", n++);
            try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM HOA_DON_BAN WHERE MaCode = ?")) {
                ps.setString(1, candidate);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return candidate;
                    }
                }
            }
        }
    }

    private HoaDonBan mapRow(ResultSet rs) throws SQLException {
        HoaDonBan hd = new HoaDonBan();
        hd.setMaHD(rs.getInt("MaHD"));
        hd.setMaCode(rs.getString("MaCode"));
        hd.setMaDH(rs.getInt("MaDH"));
        hd.setMaCodeDonHang(rs.getString("MaCodeDonHang"));
        hd.setMaNV(rs.getInt("MaNV"));
        hd.setTenNhanVien(rs.getString("TenNhanVien"));
        hd.setTenKhachHang(rs.getString("TenKhachHang"));
        hd.setTenNguoiNhan(rs.getString("TenNguoiNhan"));
        hd.setSdtNguoiNhan(rs.getString("SDTNguoiNhan"));
        hd.setDiaChiGiao(rs.getString("DiaChiGiao"));
        hd.setPhuongThucTT(rs.getString("PhuongThucTT"));
        Timestamp lap = rs.getTimestamp("NgayLap");
        hd.setNgayLap(lap != null ? lap.toLocalDateTime() : null);
        hd.setTrangThai(rs.getString("TrangThai"));
        Timestamp huy = rs.getTimestamp("NgayHuy");
        hd.setNgayHuy(huy != null ? huy.toLocalDateTime() : null);
        return hd;
    }
}
