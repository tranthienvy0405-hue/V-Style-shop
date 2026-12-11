package com.vstyleshop.service;

import com.vstyleshop.dao.SanPhamDao;
import com.vstyleshop.model.*;
import java.sql.SQLException;
import java.util.List;

/** Dịch vụ quản lý danh mục, tìm kiếm, lọc và tồn kho biến thể sản phẩm. */
public class ProductService {
    public enum DeleteOutcome {
        DA_XOA,
        NGUNG_BAN
    }

    private final SanPhamDao sanPhamDao;

    public ProductService() {
        this(new SanPhamDao());
    }

    public ProductService(SanPhamDao sanPhamDao) {
        this.sanPhamDao = sanPhamDao;
    }

    public List<LoaiSanPham> listCategories() {
        try {
            return sanPhamDao.findAllCategories();
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi tai loai san pham: " + e.getMessage(), e);
        }
    }

    public List<SanPham> listProducts(boolean onlyActive) {
        try {
            return sanPhamDao.findAllProducts(onlyActive);
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi tai danh sach san pham: " + e.getMessage(), e);
        }
    }

    public SanPham findByIdOrCode(String idOrCode) {
        if (idOrCode == null || idOrCode.isBlank()) {
            return null;
        }
        try {
            return sanPhamDao.findProductByIdOrCode(idOrCode).orElse(null);
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi tim san pham: " + e.getMessage(), e);
        }
    }

    public List<SanPham> searchProducts(String keyword, boolean onlyActive) {
        try {
            return sanPhamDao.searchProducts(keyword, onlyActive);
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi tim kiem san pham: " + e.getMessage(), e);
        }
    }

    public List<SanPham> filterProducts(Integer maLoai, String nameKeyword, Long minPrice, Long maxPrice, boolean onlyActive) {
        if (minPrice != null && minPrice < 0) {
            throw new BusinessException("Gia loc thap nhat phai >= 0.");
        }
        if (minPrice != null && maxPrice != null && maxPrice < minPrice) {
            throw new BusinessException("Gia loc cao nhat phai >= gia thap nhat.");
        }
        try {
            if (maLoai != null && sanPhamDao.findCategoryById(maLoai).isEmpty()) {
                throw new BusinessException("Khong tim thay loai san pham co MaLoai = " + maLoai);
            }
            return sanPhamDao.filterProducts(maLoai, nameKeyword, minPrice, maxPrice, onlyActive);
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi loc san pham: " + e.getMessage(), e);
        }
    }

    public LoaiSanPham createCategory(NguoiDung staff, String tenLoai) {
        requireStaff(staff);
        if (tenLoai == null || tenLoai.trim().length() < 2 || tenLoai.trim().length() > 100) {
            throw new BusinessException("Ten loai san pham phai dai 2..100 ky tu.");
        }
        String trimmed = tenLoai.trim();
        try {
            if (sanPhamDao.findCategoryByName(trimmed).isPresent()) {
                throw new BusinessException("Loai san pham '" + trimmed + "' da ton tai!");
            }
            int id = sanPhamDao.insertCategory(trimmed);
            return new LoaiSanPham(id, trimmed);
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi them loai san pham: " + e.getMessage(), e);
        }
    }

    public SanPham createProductWithVariant(NguoiDung staff, String maCode, String tenSP, int maLoai,
                                            long giaBan, String moTa, String kichCo, String mauSac, int soLuongTon) {
        requireStaff(staff);
        if (maCode == null || !maCode.trim().matches("[A-Za-z0-9_-]{2,20}")) {
            throw new BusinessException("MaCode san pham dai 2..20 ky tu (chu, so, -, _).");
        }
        validateProductCoreFields(tenSP, giaBan, moTa);
        String size = normalizeAndValidateSize(kichCo);
        String cleanColor = validateAndTrimColor(mauSac);
        if (soLuongTon < 0) {
            throw new BusinessException("So luong ton kho phai >= 0.");
        }
        try {
            if (sanPhamDao.findCategoryById(maLoai).isEmpty()) {
                throw new BusinessException("Khong tim thay loai san pham co MaLoai = " + maLoai);
            }
            String cleanCode = maCode.trim();
            if (sanPhamDao.findProductByCodeExact(cleanCode).isPresent()) {
                throw new BusinessException("Ma san pham '" + cleanCode + "' da ton tai!");
            }
            SanPham sp = new SanPham(0, cleanCode, tenSP.trim(), maLoai, null, giaBan, moTa, true);
            ChiTietSanPham ct = new ChiTietSanPham(0, 0, size, cleanColor, soLuongTon);
            int id = sanPhamDao.insertProductWithVariant(sp, ct);
            return sanPhamDao.findProductById(id)
                    .orElseThrow(() -> new BusinessException("Khong doc lai duoc san pham vua tao."));
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi them san pham: " + e.getMessage(), e);
        }
    }

    public void updateProduct(NguoiDung staff, int maSP, String tenSP, int maLoai, long giaBan, String moTa, boolean trangThai) {
        requireStaff(staff);
        validateProductCoreFields(tenSP, giaBan, moTa);
        try {
            if (sanPhamDao.findCategoryById(maLoai).isEmpty()) {
                throw new BusinessException("Khong tim thay loai san pham co MaLoai = " + maLoai);
            }
            SanPham sp = new SanPham(maSP, null, tenSP.trim(), maLoai, null, giaBan, moTa, trangThai);
            if (!sanPhamDao.updateProduct(sp)) {
                throw new BusinessException("Khong tim thay san pham co MaSP = " + maSP);
            }
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi cap nhat san pham: " + e.getMessage(), e);
        }
    }

    public ChiTietSanPham addOrUpdateVariantStock(NguoiDung staff, int maSP, String kichCo, String mauSac, int soLuongTon) {
        requireStaff(staff);
        String size = normalizeAndValidateSize(kichCo);
        String cleanColor = validateAndTrimColor(mauSac);
        if (soLuongTon < 0) {
            throw new BusinessException("So luong ton kho phai >= 0.");
        }
        try {
            if (sanPhamDao.findProductById(maSP).isEmpty()) {
                throw new BusinessException("Khong tim thay san pham co MaSP = " + maSP);
            }
            return sanPhamDao.upsertVariantStock(maSP, size, cleanColor, soLuongTon);
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi cap nhat bien the san pham: " + e.getMessage(), e);
        }
    }

    public void updateVariantStockById(NguoiDung staff, int maCTSP, int soLuongTon) {
        requireStaff(staff);
        if (soLuongTon < 0) {
            throw new BusinessException("So luong ton kho phai >= 0.");
        }
        try {
            if (!sanPhamDao.updateVariantStockById(maCTSP, soLuongTon)) {
                throw new BusinessException("Khong tim thay chi tiet san pham co MaCTSP = " + maCTSP);
            }
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi cap nhat ton kho: " + e.getMessage(), e);
        }
    }

    public DeleteOutcome deleteProductSafely(NguoiDung staff, int maSP) {
        requireStaff(staff);
        try {
            return sanPhamDao.deleteProductSafely(maSP);
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi xoa san pham: " + e.getMessage(), e);
        }
    }

    static void requireStaff(NguoiDung actor) {
        if (actor == null || actor.getMaVaiTro() != VaiTro.NHAN_VIEN || !actor.isTrangThai()) {
            throw new AuthorizationException("Chi Nhan vien ban hang hop le moi duoc thuc hien thao tac nay!");
        }
    }

    private static void validateProductCoreFields(String tenSP, long giaBan, String moTa) {
        if (tenSP == null || tenSP.trim().length() < 2 || tenSP.trim().length() > 150) {
            throw new BusinessException("Ten san pham phai dai 2..150 ky tu.");
        }
        if (giaBan < 0) {
            throw new BusinessException("Gia ban phai >= 0.");
        }
        if (moTa != null && moTa.trim().length() > 500) {
            throw new BusinessException("Mo ta san pham toi da 500 ky tu.");
        }
    }

    private static String validateAndTrimColor(String mauSac) {
        if (mauSac == null || mauSac.isBlank()) {
            throw new BusinessException("Mau sac khong duoc bo trong.");
        }
        String trimmed = mauSac.trim();
        if (trimmed.length() > 50) {
            throw new BusinessException("Mau sac toi da 50 ky tu.");
        }
        return trimmed;
    }

    private static String normalizeAndValidateSize(String kichCo) {
        if (kichCo == null || kichCo.isBlank()) {
            throw new BusinessException("Kich co khong duoc bo trong (S, M, L, XL, XXL).");
        }
        String norm = kichCo.trim().toUpperCase();
        if (!ChiTietSanPham.VALID_SIZES.contains(norm)) {
            throw new BusinessException("Kich co khong hop le! Chi chap nhan: S, M, L, XL, XXL.");
        }
        return norm;
    }
}
