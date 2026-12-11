package com.vstyleshop.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.vstyleshop.config.DatabaseConnection;
import com.vstyleshop.model.CtDonHang;
import com.vstyleshop.model.DonHang;

/** DAO quản lý DON_HANG và CT_DON_HANG bằng PreparedStatement và JDBC Transaction. */
public class DonHangDao {
    private static final String BASE_ORDER_SELECT =
        "SELECT dh.MaDH, dh.MaCode, dh.MaKH, kh.HoTen AS TenKhachHang, "
        + "dh.TenNguoiNhan, dh.SDT, dh.DiaChiGiao, dh.PhuongThucTT, "
        + "dh.TrangThaiThanhToan, dh.NgayThanhToan, dh.GhiChu, "
        + "dh.MaVoucher, dh.SoTienGiam, "
        + "dh.TrangThai, dh.NgayDat, dh.MaNVXuLy, nv.HoTen AS TenNVXuLy, "
        + "dh.NgayDuyet, dh.NgayHuy, dh.LyDoHuy "
        + "FROM DON_HANG dh "
        + "JOIN NGUOI_DUNG kh ON dh.MaKH = kh.MaND "
        + "LEFT JOIN NGUOI_DUNG nv ON dh.MaNVXuLy = nv.MaND ";

    public List<DonHang> findAll() throws SQLException {
        return queryOrders(BASE_ORDER_SELECT + "ORDER BY dh.MaDH DESC", List.of());
    }

    public List<DonHang> findByCustomer(int maKH) throws SQLException {
        return queryOrders(BASE_ORDER_SELECT + "WHERE dh.MaKH = ? ORDER BY dh.MaDH DESC", List.of(maKH));
    }

    public Optional<DonHang> findByIdOrCode(String idOrCode) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return findByIdOrCode(conn, idOrCode, false);
        }
    }

    public Optional<DonHang> findByIdOrCode(Connection conn, String idOrCode) throws SQLException {
        return findByIdOrCode(conn, idOrCode, false);
    }

    public Optional<DonHang> findByIdOrCodeForUpdate(Connection conn, String idOrCode) throws SQLException {
        return findByIdOrCode(conn, idOrCode, true);
    }

    /** Chèn mới DON_HANG kèm danh sách CT_DON_HANG trong transaction có sẵn. */
    public int insertOrderInTx(Connection conn, DonHang dh) throws SQLException {
        String tempCode = "T" + System.nanoTime();
        String insSql = "INSERT INTO DON_HANG (MaCode, MaKH, TenNguoiNhan, SDT, DiaChiGiao, "
            + "PhuongThucTT, TrangThaiThanhToan, GhiChu, TrangThai, NgayDat, MaVoucher, SoTienGiam) "
            + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        int maDH;
        try (PreparedStatement ps = conn.prepareStatement(insSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, tempCode);
            ps.setInt(2, dh.getMaKH());
            ps.setString(3, dh.getTenNguoiNhan());
            ps.setString(4, dh.getSdt());
            ps.setString(5, dh.getDiaChiGiao());
            ps.setString(6, dh.getPhuongThucTT());
            ps.setString(7, dh.getTrangThaiThanhToan());
            if (dh.getGhiChu() == null || dh.getGhiChu().isBlank()) {
                ps.setNull(8, Types.NVARCHAR);
            } else {
                ps.setString(8, dh.getGhiChu().trim());
            }
            ps.setString(9, dh.getTrangThai());
            ps.setTimestamp(10, Timestamp.valueOf(dh.getNgayDat()));
            if (dh.getMaVoucher() == null || dh.getMaVoucher().isBlank()) {
                ps.setNull(11, Types.VARCHAR);
            } else {
                ps.setString(11, dh.getMaVoucher().trim().toUpperCase());
            }
            ps.setLong(12, dh.getSoTienGiam());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Khong lay duoc MaDH sau khi tao don hang.");
                }
                maDH = keys.getInt(1);
            }
        }

        String finalCode = allocateUniqueOrderCode(conn, maDH);
        try (PreparedStatement upd = conn.prepareStatement("UPDATE DON_HANG SET MaCode = ? WHERE MaDH = ?")) {
            upd.setString(1, finalCode);
            upd.setInt(2, maDH);
            upd.executeUpdate();
        }
        dh.setMaDH(maDH);
        dh.setMaCode(finalCode);

        String itemSql = "INSERT INTO CT_DON_HANG (MaDH, MaCTSP, SoLuong, DonGiaBan) VALUES (?, ?, ?, ?)";
        try (PreparedStatement psItem = conn.prepareStatement(itemSql)) {
            for (CtDonHang ct : dh.getChiTietList()) {
                psItem.setInt(1, maDH);
                psItem.setInt(2, ct.getMaCTSP());
                psItem.setInt(3, ct.getSoLuong());
                psItem.setLong(4, ct.getDonGiaBan());
                psItem.addBatch();
            }
            psItem.executeBatch();
        }
        return maDH;
    }

    public void updateOrderStatusInTx(Connection conn, int maDH, String trangThai, Integer maNVXuLy,
                                      LocalDateTime ngayDuyet, LocalDateTime ngayHuy,
                                      String lyDoHuy, String trangThaiThanhToan) throws SQLException {
        String sql = "UPDATE DON_HANG SET TrangThai = ?, MaNVXuLy = ?, NgayDuyet = COALESCE(?, NgayDuyet), "
                + "NgayHuy = ?, LyDoHuy = ?, TrangThaiThanhToan = ? WHERE MaDH = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trangThai);
            if (maNVXuLy == null) {
                ps.setNull(2, Types.INTEGER);
            } else {
                ps.setInt(2, maNVXuLy);
            }
            if (ngayDuyet == null) {
                ps.setNull(3, Types.TIMESTAMP);
            } else {
                ps.setTimestamp(3, Timestamp.valueOf(ngayDuyet));
            }
            if (ngayHuy == null) {
                ps.setNull(4, Types.TIMESTAMP);
            } else {
                ps.setTimestamp(4, Timestamp.valueOf(ngayHuy));
            }
            if (lyDoHuy == null || lyDoHuy.isBlank()) {
                ps.setNull(5, Types.NVARCHAR);
            } else {
                ps.setString(5, lyDoHuy.trim());
            }
            ps.setString(6, trangThaiThanhToan);
            ps.setInt(7, maDH);
            ps.executeUpdate();
        }
    }

    /** Nạp danh sách chi tiết dòng hàng cho một hoặc nhiều đơn/hóa đơn dùng chung kết nối. */
    public static List<CtDonHang> findItemsByOrderId(Connection conn, int maDH) throws SQLException {
        Map<Integer, List<CtDonHang>> map = findItemsByOrderIds(conn, List.of(maDH));
        return map.getOrDefault(maDH, new ArrayList<>());
    }

    public static Map<Integer, List<CtDonHang>> findItemsByOrderIds(Connection conn, Collection<Integer> orderIds)
            throws SQLException {
        Map<Integer, List<CtDonHang>> result = new LinkedHashMap<>();
        if (orderIds.isEmpty()) {
            return result;
        }
        StringBuilder ph = new StringBuilder();
        for (Integer id : orderIds) {
            result.put(id, new ArrayList<>());
            if (ph.length() > 0) {
                ph.append(',');
            }
            ph.append('?');
        }
        String sql = "SELECT ct.MaCTDH, ct.MaDH, ct.MaCTSP, sp.MaCode AS MaCodeSP, sp.TenSP, "
                + "ctsp.KichCo, ctsp.MauSac, ct.SoLuong, ct.DonGiaBan "
                + "FROM CT_DON_HANG ct "
                + "JOIN CHI_TIET_SAN_PHAM ctsp ON ct.MaCTSP = ctsp.MaCTSP "
                + "JOIN SAN_PHAM sp ON ctsp.MaSP = sp.MaSP "
                + "WHERE ct.MaDH IN (" + ph + ") ORDER BY ct.MaCTDH";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int i = 1;
            for (Integer id : orderIds) {
                ps.setInt(i++, id);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    CtDonHang ct = new CtDonHang(
                            rs.getInt("MaCTDH"),
                            rs.getInt("MaDH"),
                            rs.getInt("MaCTSP"),
                            rs.getString("MaCodeSP"),
                            rs.getString("TenSP"),
                            rs.getString("KichCo"),
                            rs.getString("MauSac"),
                            rs.getInt("SoLuong"),
                            rs.getLong("DonGiaBan")
                    );
                    result.computeIfAbsent(ct.getMaDH(), k -> new ArrayList<>()).add(ct);
                }
            }
        }
        return result;
    }

    private Optional<DonHang> findByIdOrCode(Connection conn, String idOrCode, boolean forUpdate) throws SQLException {
        if (idOrCode == null || idOrCode.isBlank()) {
            return Optional.empty();
        }
        String trimmed = idOrCode.trim();
        Integer numericId = SanPhamDao.tryParsePositiveInt(trimmed);
        String lockHint = forUpdate ? "WITH (UPDLOCK, HOLDLOCK) " : "";
        String sql = "SELECT dh.MaDH, dh.MaCode, dh.MaKH, kh.HoTen AS TenKhachHang, "
            + "dh.TenNguoiNhan, dh.SDT, dh.DiaChiGiao, dh.PhuongThucTT, "
            + "dh.TrangThaiThanhToan, dh.NgayThanhToan, dh.GhiChu, "
            + "dh.MaVoucher, dh.SoTienGiam, "
            + "dh.TrangThai, dh.NgayDat, dh.MaNVXuLy, nv.HoTen AS TenNVXuLy, "
            + "dh.NgayDuyet, dh.NgayHuy, dh.LyDoHuy "
            + "FROM DON_HANG dh " + lockHint
            + "JOIN NGUOI_DUNG kh ON dh.MaKH = kh.MaND "
            + "LEFT JOIN NGUOI_DUNG nv ON dh.MaNVXuLy = nv.MaND "
            + (numericId != null ? "WHERE dh.MaDH = ? OR dh.MaCode = ?" : "WHERE dh.MaCode = ?");
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (numericId != null) {
                ps.setInt(1, numericId);
                ps.setString(2, trimmed);
            } else {
                ps.setString(1, trimmed);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    DonHang dh = mapRow(rs);
                    dh.setChiTietList(findItemsByOrderId(conn, dh.getMaDH()));
                    return Optional.of(dh);
                }
            }
        }
        return Optional.empty();
    }

    private List<DonHang> queryOrders(String sql, List<Object> params) throws SQLException {
        List<DonHang> list = new ArrayList<>();
        List<Integer> ids = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    DonHang dh = mapRow(rs);
                    list.add(dh);
                    ids.add(dh.getMaDH());
                }
            }
            Map<Integer, List<CtDonHang>> itemMap = findItemsByOrderIds(conn, ids);
            for (DonHang dh : list) {
                dh.setChiTietList(itemMap.getOrDefault(dh.getMaDH(), List.of()));
            }
        }
        return list;
    }

    private String allocateUniqueOrderCode(Connection conn, int seedNum) throws SQLException {
        int n = seedNum;
        while (true) {
            String candidate = String.format("DH%03d", n++);
            try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM DON_HANG WHERE MaCode = ?")) {
                ps.setString(1, candidate);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return candidate;
                    }
                }
            }
        }
    }

    private DonHang mapRow(ResultSet rs) throws SQLException {
        DonHang dh = new DonHang();
        dh.setMaDH(rs.getInt("MaDH"));
        dh.setMaCode(rs.getString("MaCode"));
        dh.setMaKH(rs.getInt("MaKH"));
        dh.setTenKhachHang(rs.getString("TenKhachHang"));
        dh.setTenNguoiNhan(rs.getString("TenNguoiNhan"));
        dh.setSdt(rs.getString("SDT"));
        dh.setDiaChiGiao(rs.getString("DiaChiGiao"));
        dh.setPhuongThucTT(rs.getString("PhuongThucTT"));
        dh.setTrangThaiThanhToan(rs.getString("TrangThaiThanhToan"));
        Timestamp tt = rs.getTimestamp("NgayThanhToan");
        dh.setNgayThanhToan(tt != null ? tt.toLocalDateTime() : null);
        dh.setGhiChu(rs.getString("GhiChu"));
        dh.setTrangThai(rs.getString("TrangThai"));
        Timestamp nd = rs.getTimestamp("NgayDat");
        dh.setNgayDat(nd != null ? nd.toLocalDateTime() : null);
        int nvId = rs.getInt("MaNVXuLy");
        dh.setMaNVXuLy(rs.wasNull() ? null : nvId);
        dh.setTenNVXuLy(rs.getString("TenNVXuLy"));
        Timestamp nduyet = rs.getTimestamp("NgayDuyet");
        dh.setNgayDuyet(nduyet != null ? nduyet.toLocalDateTime() : null);
        Timestamp nhuy = rs.getTimestamp("NgayHuy");
        dh.setNgayHuy(nhuy != null ? nhuy.toLocalDateTime() : null);
        dh.setLyDoHuy(rs.getString("LyDoHuy"));
        dh.setMaVoucher(rs.getString("MaVoucher"));
        dh.setSoTienGiam(rs.getLong("SoTienGiam"));
        return dh;
    }
    public List<DonHang> findByTrangThai(String trangThai) {
    String sql = "SELECT * FROM DON_HANG WHERE TrangThai = ? ORDER BY NgayDat ASC, MaDH ASC";
    List<DonHang> danhSach = new ArrayList<>();
    try (Connection conn = DatabaseConnection.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setString(1, trangThai);
        try (ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                danhSach.add(mapRow(rs));
            }
        }
    } catch (SQLException e) {
        throw new RuntimeException("Loi CSDL khi tai danh sach don hang theo trang thai: " + e.getMessage(), e);
    }
    return danhSach;
    }
}
