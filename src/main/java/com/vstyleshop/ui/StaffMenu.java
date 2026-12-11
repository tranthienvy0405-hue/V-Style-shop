package com.vstyleshop.ui;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import com.vstyleshop.model.ChiTietSanPham;
import com.vstyleshop.model.DonHang;
import com.vstyleshop.model.HoaDonBan;
import com.vstyleshop.model.LoaiSanPham;
import com.vstyleshop.model.NguoiDung;
import com.vstyleshop.model.SanPham;
import com.vstyleshop.model.SanPhamSapHet;
import com.vstyleshop.model.ThongKeBanHang;
import com.vstyleshop.model.TopSanPhamBanChay;
import com.vstyleshop.service.AuthorizationException;
import com.vstyleshop.service.BusinessException;
import com.vstyleshop.service.OrderService;
import com.vstyleshop.service.ProductService;
import com.vstyleshop.service.ProductService.DeleteOutcome;
import com.vstyleshop.service.ReportService;

/** Giao diện cho Nhân viên bán hàng (A4): duyệt/hủy đơn, in & xem hóa đơn, thống kê, CRUD sản phẩm. */
public class StaffMenu {
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Path INVOICE_DIR = Path.of("invoices");

    private final ProductService productService;
    private final OrderService orderService;
    private final ReportService reportService;

    public StaffMenu(ProductService productService, OrderService orderService, ReportService reportService) {
        this.productService = productService;
        this.orderService = orderService;
        this.reportService = reportService;
    }

    public void show(NguoiDung staff) {
        while (true) {
            final int menuW = 71;
            System.out.println("\n+=======================================================================+");
            System.out.println(ConsoleHelper.boxLine("   V-STYLE SHOP - NHAN VIEN BAN HANG (A4)  |  NV: "
                    + ConsoleHelper.cut(staff.getHoTen(), 20), menuW));
            System.out.println("+=======================================================================+");
            System.out.println(ConsoleHelper.boxLine("  [ 1] Xem tat ca don hang", menuW));
            System.out.println(ConsoleHelper.boxLine("  [ 2] Duyet don hang (Tru ton kho & lap hoa don)", menuW));
            System.out.println(ConsoleHelper.boxLine("  [ 3] Huy don hang (Hoan tra ton kho neu don da duyet)", menuW));
            System.out.println(ConsoleHelper.boxLine("  [ 4] In hoa don ban hang & luu file (.txt)", menuW));
            System.out.println(ConsoleHelper.boxLine("  [ 5] Xem hoa don ban hang trong thoi diem tuy chon", menuW));
            System.out.println(ConsoleHelper.boxLine("  [ 6] Xem thong ke, bao cao ban hang & canh bao ton kho", menuW));
            System.out.println(ConsoleHelper.boxLine("  -------------------------------------------------------------------", menuW));
            System.out.println(ConsoleHelper.boxLine("  [ 7] Xem danh sach san pham & bien the", menuW));
            System.out.println(ConsoleHelper.boxLine("  [ 8] Them loai san pham moi", menuW));
            System.out.println(ConsoleHelper.boxLine("  [ 9] Them san pham moi + bien the Size/Mau", menuW));
            System.out.println(ConsoleHelper.boxLine("  [10] Sua thong tin san pham", menuW));
            System.out.println(ConsoleHelper.boxLine("  [11] Them / cap nhat ton kho bien the (Size/Mau)", menuW));
            System.out.println(ConsoleHelper.boxLine("  [12] Xoa / ngung ban san pham", menuW));
            System.out.println(ConsoleHelper.boxLine("  [ 0] Dang xuat", menuW));
            System.out.println("+=======================================================================+");

            String choice = ConsoleHelper.readNonEmpty("Chon chuc nang: ");
            try {
                switch (choice) {
                    case "1" -> showAllOrders(staff);
                    case "2" -> handleApproveOrder(staff);
                    case "3" -> handleCancelOrder(staff);
                    case "4" -> handlePrintAndExportInvoice(staff);
                    case "5" -> handleViewInvoicesByDateRange(staff);
                    case "6" -> handleShowStatistics(staff);
                    case "7" -> ConsoleHelper.printProductsTable(productService.listProducts(false));
                    case "8" -> handleCreateCategory(staff);
                    case "9" -> handleCreateProduct(staff);
                    case "10" -> handleUpdateProduct(staff);
                    case "11" -> handleUpsertVariant(staff);
                    case "12" -> handleDeleteProduct(staff);
                    case "0" -> {
                        System.out.println("Da dang xuat khoi giao dien Nhan vien.");
                        return;
                    }
                    default -> System.out.println("  [!] Lua chon khong hop le!");
                }
            } catch (BusinessException | AuthorizationException e) {
                System.out.println("  [LOI] " + e.getMessage());
            }
        }
    }

    private void showAllOrders(NguoiDung staff) {
        List<DonHang> all = orderService.getAllOrders(staff);
        if (all.isEmpty()) {
            System.out.println("  Chua co don hang nao.");
            return;
        }
        for (DonHang dh : all) {
            ConsoleHelper.printOrderDetail(dh);
        }
    }

    private List<DonHang> getOrdersByStatus(NguoiDung staff, String targetStatus) {
        return orderService.getAllOrders(staff).stream()
                .filter(dh -> dh.getTrangThai() != null
                        && dh.getTrangThai().trim().equalsIgnoreCase(targetStatus))
                .toList();
    }

    private List<DonHang> printPendingOrders(NguoiDung staff, String actionLabel) {
        List<DonHang> pending = getOrdersByStatus(staff, "Chờ duyệt");
        if (pending.isEmpty()) {
            System.out.println("  [!] Hien tai khong co don hang nao dang 'Cho duyet' de " + actionLabel + ".");
            return List.of();
        }
        System.out.println("\n--- DANH SACH DON HANG DANG CHO DUYET (" + pending.size() + " don) ---");
        for (DonHang dh : pending) {
            ConsoleHelper.printOrderDetail(dh);
        }
        return pending;
    }

    private List<DonHang> printApprovedOrders(NguoiDung staff) {
        List<DonHang> approved = getOrdersByStatus(staff, "Đã duyệt");
        if (approved.isEmpty()) {
            System.out.println("  [!] Hien tai khong co don hang nao o trang thai 'Da duyet' de in hoa don.");
            return List.of();
        }
        System.out.println("\n--- DANH SACH DON HANG DA DUYET (" + approved.size() + " don) ---");
        for (DonHang dh : approved) {
            ConsoleHelper.printOrderDetail(dh);
        }
        return approved;
    }

    private boolean printProductsBeforeAction(String emptyMessage) {
        List<SanPham> products = productService.listProducts(false);
        if (products.isEmpty()) {
            System.out.println("  [!] " + emptyMessage);
            return false;
        }
        ConsoleHelper.printProductsTable(products);
        return true;
    }

    private void handleApproveOrder(NguoiDung staff) {
        List<DonHang> pending = printPendingOrders(staff, "duyet");
        if (pending.isEmpty()) {
            return;
        }
        String code = ConsoleHelper.readNonEmpty(
                "Nhap MaCode/MaDH don can duyet (VD: DH005), nhap 'all' de duyet tat ca, hoac '0' de quay lai: ").trim();
        if ("0".equals(code)) {
            System.out.println("  Da quay lai menu truoc.");
            return;
        }
        if ("all".equalsIgnoreCase(code)) {
            int successCount = 0;
            for (DonHang dh : pending) {
                try {
                    HoaDonBan hd = orderService.approveOrder(staff, dh.getMaCode());
                    System.out.println("  [OK] Da duyet don " + dh.getMaCode() + " -> Hoa don " + hd.getMaCode());
                    successCount++;
                } catch (BusinessException | AuthorizationException e) {
                    System.out.println("  [LOI] Don " + dh.getMaCode() + ": " + e.getMessage());
                }
            }
            System.out.println("  Hoan tat: da duyet " + successCount + "/" + pending.size() + " don cho duyet.");
            return;
        }
        HoaDonBan hd = orderService.approveOrder(staff, code);
        System.out.println("  [OK] Duyet don thanh cong! Da tru ton kho va lap hoa don " + hd.getMaCode() + ":");
        System.out.println(orderService.formatInvoiceText(hd));
    }

    private void handleCancelOrder(NguoiDung staff) {
        List<DonHang> pending = printPendingOrders(staff, "huy");
        if (pending.isEmpty()) {
            return;
        }
        String code = ConsoleHelper.readNonEmpty(
                "Nhap MaCode/MaDH don can huy, nhap 'all' de huy tat ca, hoac '0' de quay lai: ").trim();
        if ("0".equals(code)) {
            System.out.println("  Da quay lai menu truoc.");
            return;
        }
        if ("all".equalsIgnoreCase(code)) {
            String lyDo = ConsoleHelper.readVietnameseText("Nhap ly do huy chung cho tat ca don cho duyet: ", 3, 255);
            int successCount = 0;
            for (DonHang dh : pending) {
                try {
                    DonHang cancelled = orderService.cancelOrderByStaff(staff, dh.getMaCode(), lyDo);
                    System.out.println("  [OK] Da huy don " + cancelled.getMaCode());
                    successCount++;
                } catch (BusinessException | AuthorizationException e) {
                    System.out.println("  [LOI] Don " + dh.getMaCode() + ": " + e.getMessage());
                }
            }
            System.out.println("  Hoan tat: da huy " + successCount + "/" + pending.size() + " don cho duyet.");
            return;
        }
        String lyDo = ConsoleHelper.readVietnameseText("Nhap ly do huy don: ", 3, 255);
        DonHang dh = orderService.cancelOrderByStaff(staff, code, lyDo);
        System.out.println("  [OK] Da huy don " + dh.getMaCode()
                + " (Trang thai: " + dh.getTrangThai()
                + " | Thanh toan: " + dh.getTrangThaiThanhToan() + ").");
    }

    private void handlePrintAndExportInvoice(NguoiDung staff) {
        List<DonHang> approved = printApprovedOrders(staff);
        if (approved.isEmpty()) {
            return;
        }
        String code = ConsoleHelper.readNonEmpty(
                "Nhap MaCode hoa don (HD...) / don da duyet (DH...), nhap 'all' de in & xuat tat ca, hoac '0' de quay lai: ").trim();
        if ("0".equals(code)) {
            System.out.println("  Da quay lai menu truoc.");
            return;
        }
        if ("all".equalsIgnoreCase(code)) {
            int successCount = 0;
            for (DonHang dh : approved) {
                try {
                    HoaDonBan hd = orderService.getInvoiceDetail(staff, dh.getMaCode());
                    System.out.println(orderService.formatInvoiceText(hd));
                    Path out = orderService.exportInvoiceToTxt(staff, hd.getMaCode(), INVOICE_DIR);
                    System.out.println("  [OK] Da luu hoa don ra file UTF-8: " + out.toAbsolutePath());
                    successCount++;
                } catch (BusinessException | AuthorizationException e) {
                    System.out.println("  [LOI] Don " + dh.getMaCode() + ": " + e.getMessage());
                }
            }
            System.out.println("  Hoan tat: da xuat " + successCount + "/" + approved.size() + " hoa don.");
            return;
        }
        HoaDonBan hd = orderService.getInvoiceDetail(staff, code.toUpperCase(Locale.ROOT));
        System.out.println(orderService.formatInvoiceText(hd));
        Path out = orderService.exportInvoiceToTxt(staff, hd.getMaCode(), INVOICE_DIR);
        System.out.println("  [OK] Da luu hoa don ra file UTF-8: " + out.toAbsolutePath());
    }

    private void handleViewInvoicesByDateRange(NguoiDung staff) {
        LocalDate from = ConsoleHelper.readDate("Tu ngay (dd/MM/yyyy): ");
        LocalDate to = ConsoleHelper.readDate("Den ngay (dd/MM/yyyy): ");
        List<HoaDonBan> list = orderService.getInvoicesByDateRange(staff, from, to);
        if (list.isEmpty()) {
            System.out.println("  Khong co hoa don nao trong khoang thoi gian nay.");
            return;
        }
        final int w = 94;
        String line = "+" + "-".repeat(w) + "+";
        System.out.println("\n" + line);
        System.out.println(ConsoleHelper.boxLine(
                " MaHD   | MaDH   | Ngay lap         | Khach hang           | Trang thai | Tong tien", w));
        System.out.println(line);
        for (HoaDonBan hd : list) {
            System.out.println(ConsoleHelper.boxLine(String.format(" %-6s | %-6s | %-16s | %-20s | %-10s | %17s",
                    ConsoleHelper.cut(hd.getMaCode(), 6),
                    ConsoleHelper.cut(hd.getMaCodeDonHang(), 6),
                    hd.getNgayLap() != null ? hd.getNgayLap().format(DT_FMT) : "-",
                    ConsoleHelper.cut(hd.getTenKhachHang(), 20),
                    ConsoleHelper.cut(hd.getTrangThai(), 10),
                    ConsoleHelper.formatVnd(hd.getTongTien())), w));
        }
        System.out.println(line);
        if (ConsoleHelper.readYesNo("Xem chi tiet mot hoa don trong danh sach? (y/n): ")) {
            handlePrintAndExportInvoice(staff);
        }
    }

    private void handleShowStatistics(NguoiDung staff) {
        final int w = 67;
        ThongKeBanHang s = reportService.getSalesSummary(staff);
        System.out.println("\n+==================== BAO CAO THONG KE BAN HANG ====================+");
        System.out.println(ConsoleHelper.boxLine("  Tong so don hang         : " + s.getTongDonHang(), w));
        System.out.println(ConsoleHelper.boxLine("    - Don Cho duyet        : " + s.getDonChoDuyet(), w));
        System.out.println(ConsoleHelper.boxLine("    - Don Da duyet         : " + s.getDonDaDuyet(), w));
        System.out.println(ConsoleHelper.boxLine("    - Don Da huy           : " + s.getDonDaHuy(), w));
        System.out.println(ConsoleHelper.boxLine(String.format("  Hoa don Hop le / Da huy  : %d / %d",
                s.getSoHoaDonHopLe(), s.getSoHoaDonDaHuy()), w));
        System.out.println(ConsoleHelper.boxLine("  Tong san pham da ban     : " + s.getTongSanPhamDaBan(), w));
        System.out.println(ConsoleHelper.boxLine("  TONG DOANH THU (Hop le)  : " + ConsoleHelper.formatVnd(s.getTongDoanhThu()), w));
        System.out.println("+===================================================================+");

        List<TopSanPhamBanChay> top = reportService.getTopSellingProducts(staff, 5);
        System.out.println("\n--- TOP SAN PHAM BAN CHAY (HOA DON HOP LE) ---");
        if (top.isEmpty()) {
            System.out.println("  (Chua co du lieu ban hang hop le)");
        } else {
            for (int i = 0; i < top.size(); i++) {
                TopSanPhamBanChay t = top.get(i);
                System.out.printf("  #%d [%-5s] %-26s | Da ban: %3d | Doanh thu: %s%n",
                        i + 1, t.getMaCode(), ConsoleHelper.cut(t.getTenSP(), 26),
                        t.getTongSoLuongBan(), ConsoleHelper.formatVnd(t.getTongDoanhThu()));
            }
        }

        List<SanPhamSapHet> low = reportService.getLowStockVariants(staff, 5);
        System.out.println("\n--- CANH BAO SAN PHAM SAP HET HANG (TON <= 5) ---");
        if (low.isEmpty()) {
            System.out.println("  Tat ca bien the deu con du ton kho (> 5).");
        } else {
            for (SanPhamSapHet item : low) {
                System.out.printf("  [!] [%-5s] %-24s (%-3s / %-10s) -> Ton kho: %d%n",
                        item.getMaCodeSP(), ConsoleHelper.cut(item.getTenSP(), 24),
                        item.getKichCo(), ConsoleHelper.cut(item.getMauSac(), 10), item.getSoLuongTon());
            }
        }
    }

    private void handleCreateCategory(NguoiDung staff) {
        String ten = ConsoleHelper.readVietnameseText("Ten loai san pham moi: ", 2, 100);
        LoaiSanPham created = productService.createCategory(staff, ten);
        System.out.println("  [OK] Da them loai: MaLoai=" + created.getMaLoai() + " - " + created.getTenLoai());
    }

    private void handleCreateProduct(NguoiDung staff) {
        List<LoaiSanPham> cats = productService.listCategories();
        System.out.println("\nDanh sach loai san pham:");
        for (LoaiSanPham c : cats) {
            System.out.printf("  %d. %s%n", c.getMaLoai(), c.getTenLoai());
        }
        int maLoai = ConsoleHelper.readPositiveInt("Nhap MaLoai: ");
        if (cats.stream().noneMatch(c -> c.getMaLoai() == maLoai)) {
            System.out.println("  [!] Khong tim thay loai san pham co MaLoai = " + maLoai);
            return;
        }
        String maCode = ConsoleHelper.readCode("MaCode san pham moi (VD: SP007): ");
        String tenSP = ConsoleHelper.readVietnameseText("Ten san pham: ", 2, 150);
        long giaBan = ConsoleHelper.readPrice("Gia ban (VND): ");
        String moTa = ConsoleHelper.readOptional("Mo ta (Enter de bo qua): ");
        String size = ConsoleHelper.readClothingSize("Kich co dau tien (S/M/L/XL/XXL): ");
        String mau = ConsoleHelper.readVietnameseText("Mau sac: ", 1, 50);
        int ton = ConsoleHelper.readIntInRange("So luong ton kho ban dau (>= 0): ", 0, 1_000_000);

        SanPham created = productService.createProductWithVariant(staff, maCode, tenSP, maLoai, giaBan, moTa, size, mau, ton);
        System.out.println("  [OK] Da them san pham " + created.getMaCode() + " - " + created.getTenSP());
    }

    private void handleUpdateProduct(NguoiDung staff) {
        if (!printProductsBeforeAction("Chua co san pham nao de sua thong tin.")) {
            return;
        }
        String code = ConsoleHelper.readLookupKey("Nhap MaCode hoac MaSP can sua: ");
        SanPham existing = productService.findByIdOrCode(code);
        if (existing == null) {
            System.out.println("  [!] Khong tim thay san pham: " + code);
            return;
        }
        List<LoaiSanPham> cats = productService.listCategories();
        System.out.println("Danh sach loai san pham:");
        for (LoaiSanPham c : cats) {
            System.out.printf("  %d. %s%n", c.getMaLoai(), c.getTenLoai());
        }
        int maLoai = ConsoleHelper.readPositiveInt("MaLoai moi (hien tai " + existing.getMaLoai() + "): ");
        if (cats.stream().noneMatch(c -> c.getMaLoai() == maLoai)) {
            System.out.println("  [!] Khong tim thay loai san pham co MaLoai = " + maLoai);
            return;
        }
        String ten = ConsoleHelper.readVietnameseText("Ten moi (" + existing.getTenSP() + "): ", 2, 150);
        long giaBan = ConsoleHelper.readPrice("Gia ban moi (hien tai " + existing.getGiaBan() + "): ");
        String moTa = ConsoleHelper.readOptional("Mo ta moi (Enter de de trong): ");
        boolean trangThai = ConsoleHelper.readYesNo("Dang kinh doanh? (y = Dang ban / n = Ngung ban): ");

        productService.updateProduct(staff, existing.getMaSP(), ten, maLoai, giaBan, moTa, trangThai);
        System.out.println("  [OK] Da cap nhat san pham " + existing.getMaCode());
    }

    private void handleUpsertVariant(NguoiDung staff) {
        if (!printProductsBeforeAction("Chua co san pham nao de them/cap nhat ton kho bien the.")) {
            return;
        }
        String code = ConsoleHelper.readLookupKey("Nhap MaCode hoac MaSP can them/sua ton bien the: ");
        SanPham sp = productService.findByIdOrCode(code);
        if (sp == null) {
            System.out.println("  [!] Khong tim thay san pham: " + code);
            return;
        }
        String size = ConsoleHelper.readClothingSize("Kich co (S/M/L/XL/XXL): ");
        String mau = ConsoleHelper.readVietnameseText("Mau sac: ", 1, 50);
        int ton = ConsoleHelper.readIntInRange("So luong ton kho moi (>= 0): ", 0, 1_000_000);

        ChiTietSanPham ct = productService.addOrUpdateVariantStock(staff, sp.getMaSP(), size, mau, ton);
        System.out.println("  [OK] Da cap nhat MaCTSP=" + ct.getMaCTSP()
                + " (" + ct.getKichCo() + "/" + ct.getMauSac() + ") -> Ton=" + ct.getSoLuongTon());
    }

    private void handleDeleteProduct(NguoiDung staff) {
        if (!printProductsBeforeAction("Chua co san pham nao de xoa/ngung ban.")) {
            return;
        }
        String code = ConsoleHelper.readLookupKey("Nhap MaCode hoac MaSP can xoa: ");
        SanPham sp = productService.findByIdOrCode(code);
        if (sp == null) {
            System.out.println("  [!] Khong tim thay san pham: " + code);
            return;
        }
        if (!ConsoleHelper.readYesNo("Xac nhan xoa san pham '" + sp.getMaCode() + " - " + sp.getTenSP() + "'? (y/n): ")) {
            System.out.println("  Da huy thao tac xoa.");
            return;
        }
        DeleteOutcome outcome = productService.deleteProductSafely(staff, sp.getMaSP());
        if (outcome == DeleteOutcome.NGUNG_BAN) {
            System.out.println("  [THONG BAO] San pham da phat sinh don hang nen da chuyen sang trang thai 'Ngung ban' de giu toan ven lich su hoa don.");
        } else {
            System.out.println("  [OK] Da xoa hoan toan san pham " + sp.getMaCode() + ".");
        }
    }
}