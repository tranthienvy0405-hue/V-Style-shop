package com.vstyleshop.dao;

import com.vstyleshop.config.DatabaseConnection;
import com.vstyleshop.model.ChiTietSanPham;
import com.vstyleshop.model.LoaiSanPham;
import com.vstyleshop.model.SanPham;
import com.vstyleshop.service.BusinessException;
import com.vstyleshop.service.ProductService.DeleteOutcome;
import java.sql.*;
import java.util.*;

/** DAO quản lý LOAI_SAN_PHAM, SAN_PHAM và CHI_TIET_SAN_PHAM bằng PreparedStatement. */
public class SanPhamDao {
    private static final String BASE_PRODUCT_SELECT =
            "SELECT sp.MaSP, sp.MaCode, sp.TenSP, sp.MaLoai, lsp.TenLoai, sp.GiaBan, sp.MoTa, sp.TrangThai "
            + "FROM SAN_PHAM sp JOIN LOAI_SAN_PHAM lsp ON sp.MaLoai = lsp.MaLoai ";

    public List<LoaiSanPham> findAllCategories() throws SQLException {
        String sql = "SELECT MaLoai, TenLoai FROM LOAI_SAN_PHAM ORDER BY MaLoai";
        List<LoaiSanPham> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new LoaiSanPham(rs.getInt("MaLoai"), rs.getString("TenLoai")));
            }
        }
        return list;
    }

    public Optional<LoaiSanPham> findCategoryByName(String tenLoai) throws SQLException {
        String sql = "SELECT MaLoai, TenLoai FROM LOAI_SAN_PHAM WHERE TenLoai = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, tenLoai);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new LoaiSanPham(rs.getInt("MaLoai"), rs.getString("TenLoai")));
                }
            }
        }
        return Optional.empty();
    }

    public int insertCategory(String tenLoai) throws SQLException {
        String sql = "INSERT INTO LOAI_SAN_PHAM (TenLoai) VALUES (?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, tenLoai);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Khong lay duoc MaLoai sau khi them loai san pham.");
    }

    public List<SanPham> findAllProducts(boolean onlyActive) throws SQLException {
        return filterProducts(null, null, null, null, onlyActive);
    }

    public Optional<LoaiSanPham> findCategoryById(int maLoai) throws SQLException {
        String sql = "SELECT MaLoai, TenLoai FROM LOAI_SAN_PHAM WHERE MaLoai = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, maLoai);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new LoaiSanPham(rs.getInt("MaLoai"), rs.getString("TenLoai")));
                }
            }
        }
        return Optional.empty();
    }

    public Optional<SanPham> findProductByCodeExact(String maCode) throws SQLException {
        if (maCode == null || maCode.isBlank()) {
            return Optional.empty();
        }
        String sql = BASE_PRODUCT_SELECT + "WHERE sp.MaCode = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, maCode.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    SanPham sp = mapProduct(rs);
                    attachVariants(conn, List.of(sp));
                    return Optional.of(sp);
                }
            }
        }
        return Optional.empty();
    }

    public Optional<SanPham> findProductByIdOrCode(String idOrCode) throws SQLException {
        if (idOrCode == null || idOrCode.isBlank()) {
            return Optional.empty();
        }
        String trimmed = idOrCode.trim();
        Integer numericId = tryParsePositiveInt(trimmed);
        String sql = BASE_PRODUCT_SELECT + (numericId != null ? "WHERE sp.MaSP = ? OR sp.MaCode = ?" : "WHERE sp.MaCode = ?");
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (numericId != null) {
                ps.setInt(1, numericId);
                ps.setString(2, trimmed);
            } else {
                ps.setString(1, trimmed);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    SanPham sp = mapProduct(rs);
                    attachVariants(conn, List.of(sp));
                    return Optional.of(sp);
                }
            }
        }
        return Optional.empty();
    }

    public static Integer tryParsePositiveInt(String s) {
        if (s == null || !s.matches("\\d{1,9}")) {
            return null;
        }
        try {
            int val = Integer.parseInt(s);
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public Optional<SanPham> findProductById(int maSP) throws SQLException {
        return findProductByIdOrCode(String.valueOf(maSP));
    }

    public List<SanPham> searchProducts(String keyword, boolean onlyActive) throws SQLException {
        String kw = keyword == null ? "" : keyword.trim();
        StringBuilder sql = new StringBuilder(BASE_PRODUCT_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (onlyActive) {
            sql.append("AND sp.TrangThai = 1 ");
        }
        if (!kw.isEmpty()) {
            sql.append("AND (sp.MaCode LIKE ? OR sp.TenSP LIKE ? OR lsp.TenLoai LIKE ? OR ISNULL(sp.MoTa, N'') LIKE ?) ");
            String pat = "%" + kw + "%";
            params.add(pat);
            params.add(pat);
            params.add(pat);
            params.add(pat);
        }
        sql.append("ORDER BY sp.MaCode");
        return executeProductQuery(sql.toString(), params);
    }

    public List<SanPham> filterProducts(Integer maLoai, String nameKeyword, Long minPrice, Long maxPrice, boolean onlyActive)
            throws SQLException {
        StringBuilder sql = new StringBuilder(BASE_PRODUCT_SELECT).append("WHERE 1=1 ");
        List<Object> params = new ArrayList<>();
        if (onlyActive) {
            sql.append("AND sp.TrangThai = 1 ");
        }
        if (maLoai != null) {
            sql.append("AND sp.MaLoai = ? ");
            params.add(maLoai);
        }
        if (nameKeyword != null && !nameKeyword.isBlank()) {
            sql.append("AND (sp.TenSP LIKE ? OR sp.MaCode LIKE ?) ");
            String pat = "%" + nameKeyword.trim() + "%";
            params.add(pat);
            params.add(pat);
        }
        if (minPrice != null) {
            sql.append("AND sp.GiaBan >= ? ");
            params.add(minPrice);
        }
        if (maxPrice != null) {
            sql.append("AND sp.GiaBan <= ? ");
            params.add(maxPrice);
        }
        sql.append("ORDER BY sp.GiaBan ASC, sp.MaCode ASC");
        return executeProductQuery(sql.toString(), params);
    }

    public int insertProductWithVariant(SanPham sp, ChiTietSanPham firstVariant) throws SQLException {
        String sqlSp = "INSERT INTO SAN_PHAM (MaCode, TenSP, MaLoai, GiaBan, MoTa, TrangThai) VALUES (?, ?, ?, ?, ?, ?)";
        String sqlCt = "INSERT INTO CHI_TIET_SAN_PHAM (MaSP, KichCo, MauSac, SoLuongTon) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int maSP;
                try (PreparedStatement ps = conn.prepareStatement(sqlSp, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, sp.getMaCode());
                    ps.setString(2, sp.getTenSP());
                    ps.setInt(3, sp.getMaLoai());
                    ps.setLong(4, sp.getGiaBan());
                    if (sp.getMoTa() == null || sp.getMoTa().isBlank()) {
                        ps.setNull(5, Types.NVARCHAR);
                    } else {
                        ps.setString(5, sp.getMoTa().trim());
                    }
                    ps.setBoolean(6, sp.isTrangThai());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) {
                            throw new SQLException("Khong lay duoc MaSP.");
                        }
                        maSP = keys.getInt(1);
                    }
                }
                if (firstVariant != null) {
                    try (PreparedStatement psCt = conn.prepareStatement(sqlCt)) {
                        psCt.setInt(1, maSP);
                        psCt.setString(2, firstVariant.getKichCo());
                        psCt.setString(3, firstVariant.getMauSac());
                        psCt.setInt(4, firstVariant.getSoLuongTon());
                        psCt.executeUpdate();
                    }
                }
                conn.commit();
                return maSP;
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public boolean updateProduct(SanPham sp) throws SQLException {
        String sql = "UPDATE SAN_PHAM SET TenSP = ?, MaLoai = ?, GiaBan = ?, MoTa = ?, TrangThai = ? WHERE MaSP = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, sp.getTenSP());
            ps.setInt(2, sp.getMaLoai());
            ps.setLong(3, sp.getGiaBan());
            if (sp.getMoTa() == null || sp.getMoTa().isBlank()) {
                ps.setNull(4, Types.NVARCHAR);
            } else {
                ps.setString(4, sp.getMoTa().trim());
            }
            ps.setBoolean(5, sp.isTrangThai());
            ps.setInt(6, sp.getMaSP());
            return ps.executeUpdate() > 0;
        }
    }

    public ChiTietSanPham upsertVariantStock(int maSP, String kichCo, String mauSac, int soLuongTon) throws SQLException {
        String findSql = "SELECT MaCTSP FROM CHI_TIET_SAN_PHAM WHERE MaSP = ? AND KichCo = ? AND MauSac = ?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement(findSql)) {
                ps.setInt(1, maSP);
                ps.setString(2, kichCo);
                ps.setString(3, mauSac);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        int maCTSP = rs.getInt("MaCTSP");
                        updateVariantStock(conn, maCTSP, soLuongTon);
                        return new ChiTietSanPham(maCTSP, maSP, kichCo, mauSac, soLuongTon);
                    }
                }
            }
            String ins = "INSERT INTO CHI_TIET_SAN_PHAM (MaSP, KichCo, MauSac, SoLuongTon) VALUES (?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(ins, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, maSP);
                ps.setString(2, kichCo);
                ps.setString(3, mauSac);
                ps.setInt(4, soLuongTon);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        return new ChiTietSanPham(keys.getInt(1), maSP, kichCo, mauSac, soLuongTon);
                    }
                }
            }
        }
        throw new SQLException("Khong luu duoc chi tiet san pham.");
    }

    public boolean updateVariantStockById(int maCTSP, int soLuongTon) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return updateVariantStock(conn, maCTSP, soLuongTon);
        }
    }

    private boolean updateVariantStock(Connection conn, int maCTSP, int soLuongTon) throws SQLException {
        String sql = "UPDATE CHI_TIET_SAN_PHAM SET SoLuongTon = ? WHERE MaCTSP = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, soLuongTon);
            ps.setInt(2, maCTSP);
            return ps.executeUpdate() > 0;
        }
    }

    /** Xóa an toàn: ngưng bán (TrangThai=0) nếu đã phát sinh đơn hàng, xóa cứng nếu chưa từng được đặt. */
    public DeleteOutcome deleteProductSafely(int maSP) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement chkSp = conn.prepareStatement("SELECT 1 FROM SAN_PHAM WITH (UPDLOCK, HOLDLOCK) WHERE MaSP = ?")) {
                    chkSp.setInt(1, maSP);
                    try (ResultSet rs = chkSp.executeQuery()) {
                        if (!rs.next()) {
                            throw new BusinessException("Khong tim thay san pham co MaSP = " + maSP);
                        }
                    }
                }
                boolean hasOrders = false;
                String refSql = "SELECT 1 FROM CT_DON_HANG ct JOIN CHI_TIET_SAN_PHAM v ON ct.MaCTSP = v.MaCTSP WHERE v.MaSP = ?";
                try (PreparedStatement chkRef = conn.prepareStatement(refSql)) {
                    chkRef.setInt(1, maSP);
                    try (ResultSet rs = chkRef.executeQuery()) {
                        hasOrders = rs.next();
                    }
                }
                DeleteOutcome outcome;
                if (hasOrders) {
                    try (PreparedStatement upd = conn.prepareStatement("UPDATE SAN_PHAM SET TrangThai = 0 WHERE MaSP = ?")) {
                        upd.setInt(1, maSP);
                        upd.executeUpdate();
                    }
                    outcome = DeleteOutcome.NGUNG_BAN;
                } else {
                    try (PreparedStatement delCt = conn.prepareStatement("DELETE FROM CHI_TIET_SAN_PHAM WHERE MaSP = ?")) {
                        delCt.setInt(1, maSP);
                        delCt.executeUpdate();
                    }
                    try (PreparedStatement delSp = conn.prepareStatement("DELETE FROM SAN_PHAM WHERE MaSP = ?")) {
                        delSp.setInt(1, maSP);
                        delSp.executeUpdate();
                    }
                    outcome = DeleteOutcome.DA_XOA;
                }
                conn.commit();
                return outcome;
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    /** 1. Khách đặt đơn (Chờ duyệt): Tăng SoLuongDatTruoc, kiểm tra khả dụng */
    public void reserveStockInTx(Connection conn, int maCTSP, int qty, String itemLabelForError) throws SQLException {
        String sql = "UPDATE CHI_TIET_SAN_PHAM WITH (UPDLOCK, HOLDLOCK) "
                + "SET SoLuongDatTruoc = SoLuongDatTruoc + ? "
                + "WHERE MaCTSP = ? AND (SoLuongTon - SoLuongDatTruoc) >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, qty);
            ps.setInt(2, maCTSP);
            ps.setInt(3, qty);
            if (ps.executeUpdate() == 0) {
                throw new BusinessException("Khong du so luong kha dung cho " + itemLabelForError + ".");
            }
        }
    }

    /** 2. Hủy đơn khi đang 'Chờ duyệt': Trả lại lượng đặt trước (giảm SoLuongDatTruoc) */
    public void releaseReservedStockInTx(Connection conn, int maCTSP, int qty) throws SQLException {
        String sql = "UPDATE CHI_TIET_SAN_PHAM WITH (UPDLOCK, HOLDLOCK) "
                + "SET SoLuongDatTruoc = CASE WHEN SoLuongDatTruoc >= ? THEN SoLuongDatTruoc - ? ELSE 0 END "
                + "WHERE MaCTSP = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, qty);
            ps.setInt(2, qty);
            ps.setInt(3, maCTSP);
            ps.executeUpdate();
        }
    }

    /** 3. Nhân viên duyệt đơn (Xuất kho thực tế): Giảm đồng thời cả SoLuongDatTruoc và SoLuongTon */
    public void commitReservedStockInTx(Connection conn, int maCTSP, int qty, String itemLabelForError) throws SQLException {
        String sql = "UPDATE CHI_TIET_SAN_PHAM WITH (UPDLOCK, HOLDLOCK) "
                + "SET SoLuongTon = SoLuongTon - ?, "
                + "    SoLuongDatTruoc = CASE WHEN SoLuongDatTruoc >= ? THEN SoLuongDatTruoc - ? ELSE 0 END "
                + "WHERE MaCTSP = ? AND SoLuongTon >= ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, qty);
            ps.setInt(2, qty);
            ps.setInt(3, qty);
            ps.setInt(4, maCTSP);
            ps.setInt(5, qty);
            if (ps.executeUpdate() == 0) {
                int current = readCurrentStock(conn, maCTSP);
                throw new BusinessException("Khong du ton kho thuc te cho " + itemLabelForError + " (Ton hien tai: " + current + ").");
            }
        }
    }

    /** Trừ/cộng tồn kho nguyên tử trong transaction (chặn âm kho bằng WHERE SoLuongTon + ? >= 0). */
    public void adjustStockInTx(Connection conn, int maCTSP, int delta, String itemLabelForError) throws SQLException {
        String lockAndUpd = "UPDATE CHI_TIET_SAN_PHAM WITH (UPDLOCK, HOLDLOCK) "
                + "SET SoLuongTon = SoLuongTon + ? "
                + "WHERE MaCTSP = ? AND SoLuongTon + ? >= 0";
        try (PreparedStatement ps = conn.prepareStatement(lockAndUpd)) {
            ps.setInt(1, delta);
            ps.setInt(2, maCTSP);
            ps.setInt(3, delta);
            if (ps.executeUpdate() == 0) {
                int current = readCurrentStock(conn, maCTSP);
                throw new BusinessException("Khong du ton kho cho " + itemLabelForError + " (Ton hien tai: " + current + ").");
            }
        }
    }

    public Optional<ChiTietSanPham> findVariantJoinedForOrder(Connection conn, int maCTSP) throws SQLException {
        String sql = "SELECT ct.MaCTSP, ct.MaSP, ct.KichCo, ct.MauSac, ct.SoLuongTon, ct.SoLuongDatTruoc, "
                + "sp.MaCode, sp.TenSP, sp.GiaBan, sp.TrangThai, lsp.TenLoai "
                + "FROM CHI_TIET_SAN_PHAM ct WITH (UPDLOCK, HOLDLOCK) "
                + "JOIN SAN_PHAM sp ON ct.MaSP = sp.MaSP "
                + "JOIN LOAI_SAN_PHAM lsp ON sp.MaLoai = lsp.MaLoai "
                + "WHERE ct.MaCTSP = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, maCTSP);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    ChiTietSanPham ct = new ChiTietSanPham(
                            rs.getInt("MaCTSP"),
                            rs.getInt("MaSP"),
                            rs.getString("KichCo"),
                            rs.getString("MauSac"),
                            rs.getInt("SoLuongTon")
                    );
                    ct.setMaCodeSP(rs.getString("MaCode"));
                    ct.setTenSP(rs.getString("TenSP"));
                    ct.setTenLoai(rs.getString("TenLoai"));
                    ct.setGiaBan(rs.getLong("GiaBan"));
                    ct.setSanPhamDangBan(rs.getBoolean("TrangThai"));
                    ct.setSoLuongDatTruoc(rs.getInt("SoLuongDatTruoc"));
                    return Optional.of(ct);
                }
            }
        }
        return Optional.empty();
    }

    private int readCurrentStock(Connection conn, int maCTSP) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT SoLuongTon FROM CHI_TIET_SAN_PHAM WHERE MaCTSP = ?")) {
            ps.setInt(1, maCTSP);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private List<SanPham> executeProductQuery(String sql, List<Object> params) throws SQLException {
        List<SanPham> products = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    products.add(mapProduct(rs));
                }
            }
            attachVariants(conn, products);
        }
        return products;
    }

    private void attachVariants(Connection conn, List<SanPham> products) throws SQLException {
        if (products.isEmpty()) {
            return;
        }
        Map<Integer, SanPham> byId = new LinkedHashMap<>();
        StringBuilder placeholders = new StringBuilder();
        for (SanPham sp : products) {
            sp.setChiTietList(new ArrayList<>());
            byId.put(sp.getMaSP(), sp);
            if (placeholders.length() > 0) {
                placeholders.append(',');
            }
            placeholders.append('?');
        }
        String sql = "SELECT MaCTSP, MaSP, KichCo, MauSac, SoLuongTon, SoLuongDatTruoc FROM CHI_TIET_SAN_PHAM "
                + "WHERE MaSP IN (" + placeholders + ") ORDER BY MaSP, MaCTSP";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            int idx = 1;
            for (Integer maSP : byId.keySet()) {
                ps.setInt(idx++, maSP);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int maSP = rs.getInt("MaSP");
                    SanPham owner = byId.get(maSP);
                    if (owner != null) {
                        ChiTietSanPham ct = new ChiTietSanPham(
                                rs.getInt("MaCTSP"),
                                maSP,
                                rs.getString("KichCo"),
                                rs.getString("MauSac"),
                                rs.getInt("SoLuongTon")
                        );
                        ct.setMaCodeSP(owner.getMaCode());
                        ct.setTenSP(owner.getTenSP());
                        ct.setTenLoai(owner.getTenLoai());
                        ct.setGiaBan(owner.getGiaBan());
                        ct.setSanPhamDangBan(owner.isTrangThai());
                        ct.setSoLuongDatTruoc(rs.getInt("SoLuongDatTruoc"));
                        owner.getChiTietList().add(ct);
                    }
                }
            }
        }
    }

    private SanPham mapProduct(ResultSet rs) throws SQLException {
        return new SanPham(
                rs.getInt("MaSP"),
                rs.getString("MaCode"),
                rs.getString("TenSP"),
                rs.getInt("MaLoai"),
                rs.getString("TenLoai"),
                rs.getLong("GiaBan"),
                rs.getString("MoTa"),
                rs.getBoolean("TrangThai")
        );
    }
}
