package com.vstyleshop.dao;

import com.vstyleshop.config.DatabaseConnection;
import com.vstyleshop.model.Voucher;
import com.vstyleshop.service.BusinessException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class VoucherDao {

    public List<Voucher> findAvailableVouchers() throws SQLException {
        String sql = "SELECT * FROM VOUCHER WHERE TrangThai = 1 AND SoLuong > 0 AND NgayHetHan > GETDATE()";
        List<Voucher> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Optional<Voucher> findByCode(String code) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return findByCode(conn, code, false);
        }
    }

    public Optional<Voucher> findByCodeForUpdate(Connection conn, String code) throws SQLException {
        return findByCode(conn, code, true);
    }

    private Optional<Voucher> findByCode(Connection conn, String code, boolean forUpdate) throws SQLException {
        if (code == null || code.isBlank()) return Optional.empty();
        String lockHint = forUpdate ? "WITH (UPDLOCK, HOLDLOCK) " : "";
        String sql = "SELECT * FROM VOUCHER " + lockHint + "WHERE MaVoucher = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code.trim().toUpperCase());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public void decrementQuantityInTx(Connection conn, String maVoucher) throws SQLException {
        String sql = "UPDATE VOUCHER SET SoLuong = SoLuong - 1 WHERE MaVoucher = ? AND SoLuong > 0";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maVoucher.trim().toUpperCase());
            int affected = ps.executeUpdate();
            if (affected == 0) {
                throw new BusinessException("Voucher '" + maVoucher + "' da het luot su dung!");
            }
        }
    }

    private Voucher mapRow(ResultSet rs) throws SQLException {
        Voucher v = new Voucher();
        v.setMaVoucher(rs.getString("MaVoucher"));
        v.setMoTa(rs.getString("MoTa"));
        v.setLoaiGiam(rs.getString("LoaiGiam"));
        v.setGiaTriGiam(rs.getLong("GiaTriGiam"));
        v.setDonToiThieu(rs.getLong("DonToiThieu"));
        long maxGiam = rs.getLong("GiamToiDa");
        v.setGiamToiDa(rs.wasNull() ? null : maxGiam);
        v.setSoLuong(rs.getInt("SoLuong"));
        Timestamp exp = rs.getTimestamp("NgayHetHan");
        v.setNgayHetHan(exp != null ? exp.toLocalDateTime() : null);
        v.setTrangThai(rs.getBoolean("TrangThai"));
        return v;
    }
}