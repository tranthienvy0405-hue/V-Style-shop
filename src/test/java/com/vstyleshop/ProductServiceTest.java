package com.vstyleshop;

import com.vstyleshop.model.NguoiDung;
import com.vstyleshop.model.SanPham;
import com.vstyleshop.service.AuthService;
import com.vstyleshop.service.AuthorizationException;
import com.vstyleshop.service.BusinessException;
import com.vstyleshop.service.ProductService;
import com.vstyleshop.service.ProductService.DeleteOutcome;
import com.vstyleshop.ui.ConsoleHelper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Kiểm thử tìm kiếm, lọc sản phẩm (A3), CRUD sản phẩm & xóa an toàn (A4). */
class ProductServiceTest {
    private AuthService authService;
    private ProductService productService;

    @BeforeEach
    void setUp() throws Exception {
        TestDbSupport.resetSeedData();
        authService = new AuthService();
        productService = new ProductService();
    }

    @Test
    void customerCanSearchAndFilterProductsByCategoryNameAndPriceRange() {
        List<SanPham> allActive = productService.listProducts(true);
        assertEquals(6, allActive.size());
        assertEquals(14, allActive.stream().mapToInt(sp -> sp.getChiTietList().size()).sum());

        List<SanPham> search = productService.searchProducts("Oxford", true);
        assertEquals(1, search.size());
        assertEquals("SP003", search.get(0).getMaCode());

        List<SanPham> byCatAndPrice = productService.filterProducts(1, "Áo", 200_000L, 350_000L, true);
        assertEquals(1, byCatAndPrice.size());
        assertEquals("SP002", byCatAndPrice.get(0).getMaCode());

        List<SanPham> priceRangeAll = productService.filterProducts(null, null, 400_000L, 500_000L, true);
        assertEquals(2, priceRangeAll.size()); // SP004 (489k) & SP005 (429k)
    }

    @Test
    void staffCanCreateUpdateAndValidateProductAndVariants() {
        NguoiDung staff = authService.loginForShop("nv_quynh", "123456");
        NguoiDung customer = authService.loginForShop("kh_an", "123456");

        assertThrows(AuthorizationException.class,
                () -> productService.createProductWithVariant(customer, "SP999", "Hàng Lậu", 1,
                        100_000L, null, "M", "Đen", 5));

        assertThrows(BusinessException.class,
                () -> productService.createProductWithVariant(staff, "SP007", "Size Sai", 1,
                        100_000L, null, "XS", "Đen", 5));

        SanPham created = productService.createProductWithVariant(staff, "SP007", "Áo Hoodie Nỉ", 4,
                450_000L, "Nỉ bông ấm", "L", "Xám", 10);
        assertEquals("SP007", created.getMaCode());
        assertEquals(1, created.getChiTietList().size());

        productService.addOrUpdateVariantStock(staff, created.getMaSP(), "XL", "Đen", 8);
        productService.updateProduct(staff, created.getMaSP(), "Áo Hoodie Nỉ Pro", 4, 470_000L, "Nỉ ngoại", true);
        SanPham reloaded = productService.findByIdOrCode("SP007");
        assertEquals(470_000L, reloaded.getGiaBan());
        assertEquals(2, reloaded.getChiTietList().size());

        assertThrows(BusinessException.class,
                () -> productService.updateVariantStockById(staff, created.getChiTietList().get(0).getMaCTSP(), -1));
    }

    @Test
    void deletingOrderedProductSoftDisablesWhileUnusedProductDeletesHard() {
        NguoiDung staff = authService.loginForShop("nv_quynh", "123456");

        // SP001 (MaSP=1) đã nằm trong CT_DON_HANG -> phải chuyển ngưng bán (TrangThai=0), giữ toàn vẹn hóa đơn cũ
        SanPham ordered = productService.findByIdOrCode("SP001");
        assertEquals(DeleteOutcome.NGUNG_BAN, productService.deleteProductSafely(staff, ordered.getMaSP()));
        assertFalse(productService.findByIdOrCode("SP001").isTrangThai());
        assertFalse(productService.listProducts(true).stream().anyMatch(p -> "SP001".equals(p.getMaCode())));

        // Sản phẩm mới chưa có đơn hàng -> xóa cứng hoàn toàn
        SanPham fresh = productService.createProductWithVariant(staff, "SP008", "Quần Short Kaki", 3,
                250_000L, null, "M", "Be", 12);
        assertEquals(DeleteOutcome.DA_XOA, productService.deleteProductSafely(staff, fresh.getMaSP()));
        assertNull(productService.findByIdOrCode("SP008"));
    }

    @Test
    void edgeCasesAllowNumericCodeBlockInvalidCategoryAndHandleOverflowAndBomSafely() {
        NguoiDung staff = authService.loginForShop("nv_quynh", "123456");

        // MaCode toàn số ("01") không được va chạm nhầm với MaSP=1 (SP001)
        SanPham numericCodeSp = productService.createProductWithVariant(staff, "01", "Áo Thun Mã Số", 1,
                199_000L, null, "M", "Trắng", 5);
        assertEquals("01", numericCodeSp.getMaCode());

        // Tra cứu chuỗi số > Integer.MAX_VALUE trả null an toàn (không ném NumberFormatException)
        assertNull(productService.findByIdOrCode("999999999999"));

        // MaLoai không tồn tại bị chặn ở tầng Service thay vì lỗi FK thô
        assertThrows(BusinessException.class,
                () -> productService.createProductWithVariant(staff, "SP998", "Áo Test", 9999,
                        150_000L, null, "M", "Đen", 3));
        assertThrows(BusinessException.class,
                () -> productService.updateProduct(staff, numericCodeSp.getMaSP(), "Áo Sửa", 9999,
                        150_000L, null, true));

        // Kiểm tra lọc BOM UTF-8 và căn lề khung bảng ASCII
        assertEquals("1", ConsoleHelper.sanitizeLine("\uFEFF1 "));
        String boxed = ConsoleHelper.boxLine("V-Style Shop", 20);
        assertEquals(22, boxed.length());
        assertTrue(boxed.startsWith("|") && boxed.endsWith("|"));
    }
}
