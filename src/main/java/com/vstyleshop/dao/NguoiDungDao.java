package com.vstyleshop.dao;

import com.vstyleshop.config.DatabaseConnection;
import com.vstyleshop.model.NguoiDung;
import com.vstyleshop.model.VaiTro;
import com.vstyleshop.service.BusinessException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** DAO truy xuất và cập nhật bảng VAI_TRO và NGUOI_DUNG bằng PreparedStatement. */
public class NguoiDungDao {
    private static final String BASE_SELECT =
            "SELECT nd.MaND, nd.TenDangNhap, nd.MatKhau, nd.HoTen, nd.SDT, nd.Email, nd.DiaChi, "
            + "nd.MaVaiTro, vt.TenVaiTro, nd.TrangThai "
            + "FROM NGUOI_DUNG nd JOIN VAI_TRO vt ON nd.MaVaiTro = vt.MaVaiTro ";

    public List<VaiTro> findAllRoles() throws SQLException {
        String sql = "SELECT MaVaiTro, TenVaiTro FROM VAI_TRO ORDER BY MaVaiTro";
        List<VaiTro> roles = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                roles.add(new VaiTro(rs.getInt("MaVaiTro"), rs.getString("TenVaiTro")));
            }
        }
        return roles;
    }

    public Optional<NguoiDung> findByUsername(String username) throws SQLException {
        String sql = BASE_SELECT + "WHERE nd.TenDangNhap = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public Optional<NguoiDung> findById(int maND) throws SQLException {
        String sql = BASE_SELECT + "WHERE nd.MaND = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, maND);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public List<NguoiDung> findAll() throws SQLException {
        String sql = BASE_SELECT + "ORDER BY nd.MaND";
        List<NguoiDung> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public int insert(NguoiDung user) throws SQLException {
        String sql = "INSERT INTO NGUOI_DUNG (TenDangNhap, MatKhau, HoTen, SDT, Email, DiaChi, MaVaiTro, TrangThai) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getTenDangNhap());
            ps.setString(2, user.getMatKhau());
            ps.setString(3, user.getHoTen());
            ps.setString(4, user.getSdt());
            setNullableString(ps, 5, user.getEmail());
            setNullableString(ps, 6, user.getDiaChi());
            ps.setInt(7, user.getMaVaiTro());
            ps.setBoolean(8, user.isTrangThai());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Khong lay duoc MaND sau khi them nguoi dung.");
    }

    public boolean updateProfile(int maND, String hoTen, String sdt, String email,
                                 String diaChi, String newPasswordOrNull) throws SQLException {
        boolean updatePass = newPasswordOrNull != null && !newPasswordOrNull.isBlank();
        String sql = updatePass
                ? "UPDATE NGUOI_DUNG SET HoTen = ?, SDT = ?, Email = ?, DiaChi = ?, MatKhau = ? WHERE MaND = ?"
                : "UPDATE NGUOI_DUNG SET HoTen = ?, SDT = ?, Email = ?, DiaChi = ? WHERE MaND = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, hoTen);
            ps.setString(2, sdt);
            setNullableString(ps, 3, email);
            setNullableString(ps, 4, diaChi);
            if (updatePass) {
                ps.setString(5, newPasswordOrNull);
                ps.setInt(6, maND);
            } else {
                ps.setInt(5, maND);
            }
            return ps.executeUpdate() > 0;
        }
    }

    /** Cập nhật vai trò / trạng thái trong transaction, đảm bảo không mất Admin hoạt động cuối cùng. */
    public void updateRoleAndStatusSafely(int targetMaND, int newRole, boolean newStatus) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                NguoiDung target = findByIdForUpdate(conn, targetMaND)
                        .orElseThrow(() -> new BusinessException("Khong tim thay nguoi dung co MaND = " + targetMaND));

                boolean removingActiveAdmin = target.getMaVaiTro() == VaiTro.ADMIN
                        && target.isTrangThai()
                        && (newRole != VaiTro.ADMIN || !newStatus);
                if (removingActiveAdmin && countActiveAdmins(conn) <= 1) {
                    throw new BusinessException("Khong the khoa hoac ha quyen Admin hoat dong cuoi cung!");
                }

                String upd = "UPDATE NGUOI_DUNG SET MaVaiTro = ?, TrangThai = ? WHERE MaND = ?";
                try (PreparedStatement ps = conn.prepareStatement(upd)) {
                    ps.setInt(1, newRole);
                    ps.setBoolean(2, newStatus);
                    ps.setInt(3, targetMaND);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /** Xóa user nếu không phải Admin cuối cùng và chưa phát sinh đơn hàng / hóa đơn. */
    public void deleteUserSafely(int targetMaND) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                NguoiDung target = findByIdForUpdate(conn, targetMaND)
                        .orElseThrow(() -> new BusinessException("Khong tim thay nguoi dung co MaND = " + targetMaND));

                if (target.getMaVaiTro() == VaiTro.ADMIN && target.isTrangThai() && countActiveAdmins(conn) <= 1) {
                    throw new BusinessException("Khong the xoa Admin hoat dong cuoi cung!");
                }
                if (hasReferences(conn, targetMaND)) {
                    throw new BusinessException(
                            "Tai khoan da phat sinh don hang hoac hoa don. Vui long chon chuc nang Khoa tai khoan!");
                }

                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM NGUOI_DUNG WHERE MaND = ?")) {
                    ps.setInt(1, targetMaND);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    private Optional<NguoiDung> findByIdForUpdate(Connection conn, int maND) throws SQLException {
        String sql = "SELECT nd.MaND, nd.TenDangNhap, nd.MatKhau, nd.HoTen, nd.SDT, nd.Email, nd.DiaChi, "
                + "nd.MaVaiTro, vt.TenVaiTro, nd.TrangThai "
                + "FROM NGUOI_DUNG nd WITH (UPDLOCK, HOLDLOCK) "
                + "JOIN VAI_TRO vt ON nd.MaVaiTro = vt.MaVaiTro "
                + "WHERE nd.MaND = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, maND);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    private int countActiveAdmins(Connection conn) throws SQLException {
        String sql = "SELECT COUNT(*) FROM NGUOI_DUNG WITH (UPDLOCK, HOLDLOCK) WHERE MaVaiTro = ? AND TrangThai = 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, VaiTro.ADMIN);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private boolean hasReferences(Connection conn, int maND) throws SQLException {
        String sql = "SELECT CASE WHEN EXISTS (SELECT 1 FROM DON_HANG WHERE MaKH = ? OR MaNVXuLy = ?) "
                + "OR EXISTS (SELECT 1 FROM HOA_DON_BAN WHERE MaNV = ?) THEN 1 ELSE 0 END";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, maND);
            ps.setInt(2, maND);
            ps.setInt(3, maND);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) == 1;
            }
        }
    }

    private static void setNullableString(PreparedStatement ps, int idx, String value) throws SQLException {
        if (value == null || value.isBlank()) {
            ps.setNull(idx, Types.NVARCHAR);
        } else {
            ps.setString(idx, value.trim());
        }
    }

    private NguoiDung mapRow(ResultSet rs) throws SQLException {
        return new NguoiDung(
                rs.getInt("MaND"),
                rs.getString("TenDangNhap"),
                rs.getString("MatKhau"),
                rs.getString("HoTen"),
                rs.getString("SDT"),
                rs.getString("Email"),
                rs.getString("DiaChi"),
                rs.getInt("MaVaiTro"),
                rs.getString("TenVaiTro"),
                rs.getBoolean("TrangThai")
        );
    }
}
