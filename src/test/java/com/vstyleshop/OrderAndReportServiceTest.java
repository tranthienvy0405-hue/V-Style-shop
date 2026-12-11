package com.vstyleshop;

import com.vstyleshop.model.*;
import com.vstyleshop.service.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** Kiểm thử đặt hàng, Transaction duyệt/hủy/rollback, xuất hóa đơn và thống kê (A3 + A4). */
class OrderAndReportServiceTest {
    private AuthService authService;
    private ProductService productService;
    private OrderService orderService;
    private ReportService reportService;

    @BeforeEach
    void setUp() throws Exception {
        TestDbSupport.resetSeedData();
        authService = new AuthService();
        productService = new ProductService();
        orderService = new OrderService();
        reportService = new ReportService();
    }

    @Test
    void customerCanPlaceOrderAndCancelOwnPendingOrderOnly() {
        NguoiDung an = authService.loginForShop("kh_an", "123456");
        NguoiDung binh = authService.loginForShop("kh_binh", "123456");

        Map<Integer, Integer> cart = new LinkedHashMap<>();
        cart.put(1, 2); // SP001 M Trắng (189k, tồn 25)
        cart.put(4, 1); // SP002 M Xanh Navy (299k, tồn 15)

        DonHang order = orderService.placeOrder(an, "Nguyễn Minh An", "0912345001", "Q.Thu Duc",
                DonHang.PTTT_COD, "Giao chiều", cart);
        assertEquals(DonHang.TRANG_THAI_CHO_DUYET, order.getTrangThai());
        assertEquals(677_000L, order.getTongTien());
        assertEquals(2, order.getChiTietList().size());

        // Khách khác không thể hủy đơn của An
        assertThrows(AuthorizationException.class,
                () -> orderService.cancelOwnPendingOrder(binh, order.getMaCode(), "Hủy giùm"));

        // An tự hủy đơn chờ duyệt thành công
        orderService.cancelOwnPendingOrder(an, order.getMaCode(), "Đổi mẫu khác");
        assertEquals(DonHang.TRANG_THAI_DA_HUY, orderService.getOrderDetail(order.getMaCode()).getTrangThai());
    }

    @Test
    void approveOrderDeductsStockCreatesInvoiceAndBlocksDoubleApprove() {
        NguoiDung staff = authService.loginForShop("nv_quynh", "123456");
        // Seed DH005 đang Chờ duyệt: MaCTSP 5 (SP002 L tồn 2) SL=1; MaCTSP 11 (SP005 M tồn 11) SL=1
        HoaDonBan hd = orderService.approveOrder(staff, "DH005");
        assertNotNull(hd);
        assertEquals(HoaDonBan.TRANG_THAI_HOP_LE, hd.getTrangThai());

        DonHang approved = orderService.getOrderDetail("DH005");
        assertEquals(DonHang.TRANG_THAI_DA_DUYET, approved.getTrangThai());
        assertEquals(staff.getMaND(), approved.getMaNVXuLy());

        int tonSau5 = findVariantStock("SP002", 5);
        int tonSau11 = findVariantStock("SP005", 11);
        assertEquals(1, tonSau5);
        assertEquals(10, tonSau11);

        // Chặn duyệt lặp lần 2
        assertThrows(BusinessException.class, () -> orderService.approveOrder(staff, "DH005"));
    }

    @Test
    void approveOrderRollsBackAtomicallyWhenSecondLineLacksStock() {
        NguoiDung an = authService.loginForShop("kh_an", "123456");
        NguoiDung staff = authService.loginForShop("nv_vy", "123456");

        // Đặt 2 món trong khi cả hai còn đủ ở thời điểm đặt: MaCTSP 1 (tồn 25) mua 2; MaCTSP 5 (tồn 2) mua 2
        Map<Integer, Integer> cart = new LinkedHashMap<>();
        cart.put(1, 2);
        cart.put(5, 2);
        DonHang order = orderService.placeOrder(an, "Nguyễn Minh An", "0912345001", "273 An Dương Vương, Q.5", DonHang.PTTT_COD, null, cart);

        // Trong lúc chờ duyệt, tồn kho dòng 2 (MaCTSP=5) bị duyệt cho đơn DH005 (mua 1) nên chỉ còn 1 (< 2)
        orderService.approveOrder(staff, "DH005");
        assertEquals(1, findVariantStock("SP002", 5));

        int stockBeforeRollback = findVariantStock("SP001", 1); // 25
        assertThrows(BusinessException.class, () -> orderService.approveOrder(staff, order.getMaCode()));

        // Giao dịch phải rollback nguyên tử: dòng 1 KHÔNG bị trừ nhầm, đơn vẫn Chờ duyệt, không có hóa đơn
        assertEquals(stockBeforeRollback, findVariantStock("SP001", 1));
        assertEquals(DonHang.TRANG_THAI_CHO_DUYET, orderService.getOrderDetail(order.getMaCode()).getTrangThai());
        assertThrows(BusinessException.class, () -> orderService.getInvoiceDetail(staff, order.getMaCode()));
    }

    @Test
    void cancelApprovedOrderRestoresStockCancelsInvoiceAndMarksRefunded() {
        NguoiDung staff = authService.loginForShop("nv_vy", "123456");
        // Seed DH001 (Đã duyệt, Đã thanh toán, HD001 Hợp lệ): MaCTSP 1 SL=2 (tồn 25), MaCTSP 4 SL=1 (tồn 15)
        DonHang cancelled = orderService.cancelOrderByStaff(staff, "DH001", "Khách trả hàng do nhầm size");
        assertEquals(DonHang.TRANG_THAI_DA_HUY, cancelled.getTrangThai());
        assertEquals(DonHang.TT_DA_HOAN_TIEN, cancelled.getTrangThaiThanhToan());
        assertEquals(27, findVariantStock("SP001", 1));
        assertEquals(16, findVariantStock("SP002", 4));

        HoaDonBan hd = orderService.getInvoiceDetail(staff, "HD001");
        assertEquals(HoaDonBan.TRANG_THAI_DA_HUY, hd.getTrangThai());
        assertNotNull(hd.getNgayHuy());

        // Chặn hủy lần 2 để không hoàn kho gấp đôi
        assertThrows(BusinessException.class,
                () -> orderService.cancelOrderByStaff(staff, "DH001", "Hủy lại lần 2"));
        assertEquals(27, findVariantStock("SP001", 1));
    }

    @Test
    void invoicesDateRangeAndUtf8ExportAndSalesReportsMatchSeedData(@TempDir Path tempDir) throws Exception {
        NguoiDung staff = authService.loginForShop("nv_quynh", "123456");

        List<HoaDonBan> range = orderService.getInvoicesByDateRange(
                staff, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 20));
        assertEquals(2, range.size()); // HD001 (10/11), HD002 (18/11)

        // Không cho in hóa đơn đối với đơn chưa duyệt (DH005)
        assertThrows(BusinessException.class, () -> orderService.exportInvoiceToTxt(staff, "DH005", tempDir));

        Path exported = orderService.exportInvoiceToTxt(staff, "HD001", tempDir);
        assertTrue(Files.exists(exported));
        String content = Files.readString(exported, StandardCharsets.UTF_8);
        assertTrue(content.contains("HD001"));
        assertTrue(content.contains("Nguyễn Minh An"));
        assertTrue(content.contains("677,000"));

        ThongKeBanHang summary = reportService.getSalesSummary(staff);
        assertEquals(6, summary.getTongDonHang());
        assertEquals(3, summary.getSoHoaDonHopLe());
        assertEquals(1, summary.getSoHoaDonDaHuy());
        assertEquals(8, summary.getTongSanPhamDaBan());
        assertEquals(2_842_000L, summary.getTongDoanhThu());

        List<TopSanPhamBanChay> top = reportService.getTopSellingProducts(staff, 3);
        assertEquals("SP003", top.get(0).getMaCode());
        assertEquals(3, top.get(0).getTongSoLuongBan());

        List<SanPhamSapHet> lowStock = reportService.getLowStockVariants(staff, 5);
        assertEquals(3, lowStock.size());
        assertEquals(0, lowStock.get(0).getSoLuongTon());
    }

    @Test
    void numericOverflowOrderLookupAndExcessiveLengthThrowBusinessException() {
        NguoiDung an = authService.loginForShop("kh_an", "123456");
        NguoiDung staff = authService.loginForShop("nv_quynh", "123456");

        assertThrows(BusinessException.class, () -> orderService.getOrderDetail("999999999999"));
        assertThrows(BusinessException.class, () -> orderService.approveOrder(staff, "999999999999"));
        assertThrows(BusinessException.class,
                () -> orderService.cancelOrderByStaff(staff, "999999999999", "Không tồn tại"));

        String tooLong = "x".repeat(260);
        assertThrows(BusinessException.class,
                () -> orderService.placeOrder(an, "Nguyễn Minh An", "0912345001", "273 An Dương Vương, Q.5",
                        DonHang.PTTT_COD, tooLong, Map.of(1, 1)));
        assertThrows(BusinessException.class,
                () -> orderService.cancelOwnPendingOrder(an, "DH005", tooLong));
    }

    private int findVariantStock(String maCodeSP, int maCTSP) {
        SanPham sp = productService.findByIdOrCode(maCodeSP);
        return sp.getChiTietList().stream()
                .filter(ct -> ct.getMaCTSP() == maCTSP)
                .findFirst()
                .orElseThrow()
                .getSoLuongTon();
    }
}
