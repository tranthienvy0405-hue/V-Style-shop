package com.vstyleshop.ui;

import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.vstyleshop.model.ChiTietSanPham;
import com.vstyleshop.model.CtDonHang;
import com.vstyleshop.model.DonHang;
import com.vstyleshop.model.LoaiSanPham;
import com.vstyleshop.model.NguoiDung;
import com.vstyleshop.model.SanPham;
import com.vstyleshop.model.Voucher;
import com.vstyleshop.service.AuthorizationException;
import com.vstyleshop.service.BusinessException;
import com.vstyleshop.service.OrderService;
import com.vstyleshop.service.ProductService;

/** Giao diện cho Người mua hàng (A3): xem hàng hóa, tìm kiếm, lọc theo tên/giá, đặt mua và hủy đơn chờ. */
public class CustomerMenu {
    private final ProductService productService;
    private final OrderService orderService;

    public CustomerMenu(ProductService productService, OrderService orderService) {
        this.productService = productService;
        this.orderService = orderService;
    }

    public void show(NguoiDung customer) {
        while (true) {
            final int menuW = 71;
            System.out.println("\n+=======================================================================+");
            System.out.println(ConsoleHelper.boxLine("   V-STYLE SHOP - NGUOI MUA HANG (A3)   |   Xin chao: "
                    + ConsoleHelper.cut(customer.getHoTen(), 16), menuW));
            System.out.println("+=======================================================================+");
            System.out.println(ConsoleHelper.boxLine("  [1] Xem danh sach quan ao & so luong ton kho (theo Size/Mau)", menuW));
            System.out.println(ConsoleHelper.boxLine("  [2] Tim kiem san pham theo ten / ma / loai", menuW));
            System.out.println(ConsoleHelper.boxLine("  [3] Loc san pham theo loai, ten va khoang gia ban", menuW));
            System.out.println(ConsoleHelper.boxLine("  [4] Dat mua hang", menuW));
            System.out.println(ConsoleHelper.boxLine("  [5] Xem lich su don hang cua toi", menuW));
            System.out.println(ConsoleHelper.boxLine("  [6] Huy don hang dang Cho duyet", menuW));
            System.out.println(ConsoleHelper.boxLine("  [0] Dang xuat", menuW));
            System.out.println("+=======================================================================+");

            String choice = ConsoleHelper.readNonEmpty("Chon chuc nang: ");
            try {
                switch (choice) {
                    case "1" -> ConsoleHelper.printProductsTable(productService.listProducts(true));
                    case "2" -> {
                        String kw = ConsoleHelper.readNonEmpty("Nhap tu khoa tim kiem (ma SP, ten SP, loai): ");
                        ConsoleHelper.printProductsTable(productService.searchProducts(kw, true));
                    }
                    case "3" -> handleFilterProducts();
                    case "4" -> handleCreateOrder(customer);
                    case "5" -> showMyOrders(customer);
                    case "6" -> handleCancelOwnOrder(customer);
                    case "0" -> {
                        System.out.println("Da dang xuat.");
                        return;
                    }
                    default -> System.out.println("  [!] Lua chon khong hop le!");
                }
            } catch (BusinessException | AuthorizationException e) {
                System.out.println("  [LOI] " + e.getMessage());
            }
        }
    }

    private void handleFilterProducts() {
        List<LoaiSanPham> cats = productService.listCategories();
        System.out.println("\nDanh sach loai san pham:");
        Set<Integer> validCategoryIds = new HashSet<>();
        for (LoaiSanPham c : cats) {
            System.out.printf("  %d. %s%n", c.getMaLoai(), c.getTenLoai());
            validCategoryIds.add(c.getMaLoai());
        }

        Integer maLoai = null;
        while (true) {
            String catRaw = ConsoleHelper.readOptional("Nhap MaLoai can loc (Enter de bo qua): ");
            if (catRaw.isEmpty()) {
                break;
            }
            try {
                int parsed = Integer.parseInt(catRaw);
                if (!validCategoryIds.contains(parsed)) {
                    System.out.println("  [!] MaLoai khong hop le! Vui long chon trong danh sach tren (hoac Enter de bo qua).");
                    continue;
                }
                maLoai = parsed;
                break;
            } catch (NumberFormatException e) {
                System.out.println("  [!] MaLoai phai la so nguyen.");
            }
        }

        String nameKw = ConsoleHelper.readOptional("Ten / ma san pham (Enter de bo qua): ");
        Long minP = ConsoleHelper.readOptionalFilterPrice("Gia thap nhat VND (Enter de bo qua): ");
        Long maxP = ConsoleHelper.readOptionalFilterPrice("Gia cao nhat VND (Enter de bo qua): ");

        ConsoleHelper.printProductsTable(productService.filterProducts(maLoai, nameKw, minP, maxP, true));
    }

    private void handleCreateOrder(NguoiDung customer) {
        List<SanPham> active = productService.listProducts(true);
        ConsoleHelper.printProductsTable(active);

        Map<Integer, ChiTietSanPham> variantLookup = new LinkedHashMap<>();
        for (SanPham sp : active) {
            for (ChiTietSanPham ct : sp.getChiTietList()) {
                variantLookup.put(ct.getMaCTSP(), ct);
            }
        }
        if (variantLookup.isEmpty()) {
            System.out.println("  [!] Hien chua co bien the san pham nao de dat mua.");
            return;
        }

        Map<Integer, Integer> cart = new LinkedHashMap<>();
        while (true) {
            int maCTSP = ConsoleHelper.readIntInRange("\nNhap MaCTSP muon mua (hoac 0 de hoan tat gio hang): ", 0, 1_000_000);
            if (maCTSP == 0) {
                break;
            }
            ChiTietSanPham ct = variantLookup.get(maCTSP);
            if (ct == null) {
                System.out.println("  [!] Khong tim thay bien the co MaCTSP = " + maCTSP);
                continue;
            }
            if (ct.getSoLuongKhaDung() <= 0) {
                System.out.println("  [!] Bien the nay da het hang (hoac da duoc dat het)!");
                continue;
            }
            int alreadyInCart = cart.getOrDefault(maCTSP, 0);
            int remain = ct.getSoLuongKhaDung() - alreadyInCart;
            if (remain <= 0) {
                System.out.println("  [!] Ban da chon toi da so luong ton kho cua bien the nay!");
                continue;
            }
            int qty = ConsoleHelper.readIntInRange(
                    String.format("Nhap so luong cho %s (%s/%s, con co the mua %d): ",
                            ct.getTenSP(), ct.getKichCo(), ct.getMauSac(), remain),
                    1, remain);
            cart.put(maCTSP, alreadyInCart + qty);
            printCart(cart, variantLookup);
        }

        if (cart.isEmpty()) {
            System.out.println("  Gio hang trong, da huy thao tac dat mua.");
            return;
        }

        System.out.println("\n--- THONG TIN NHAN HANG & THANH TOAN ---");

        // 1. Validate Tên người nhận (2..100 ký tự, chỉ gồm chữ cái và khoảng trắng)
        String defaultName = customer.getHoTen() != null ? customer.getHoTen().trim() : "";
        String tenNhan;
        while (true) {
            String input = ConsoleHelper.readOptional("Ten nguoi nhan (Enter = " + defaultName + "): ");
            tenNhan = input.isBlank() ? defaultName : input.trim();
            if (tenNhan.length() >= 2 && tenNhan.length() <= 100 && tenNhan.matches("[\\p{L} ]+")) {
                break;
            }
            System.out.println("  [!] Ten nguoi nhan phai dai 2..100 ky tu va chi chua chu cai.");
        }

        // 2. Validate SĐT người nhận (bắt buộc đúng 10 chữ số, bắt đầu bằng số 0)
        String defaultPhone = customer.getSdt() != null ? customer.getSdt().trim() : "";
        String sdt;
        while (true) {
            String input = ConsoleHelper.readOptional("SDT nhan hang (10 so, Enter = " + defaultPhone + "): ");
            sdt = input.isBlank() ? defaultPhone : input.trim();
            if (sdt.matches("0\\d{9}")) {
                break;
            }
            System.out.println("  [!] So dien thoai khong hop le! Phai bat dau bang so 0 va co dung 10 chu so.");
        }

        // 3. Validate Địa chỉ giao hàng (5..255 ký tự, phải chứa ít nhất một chữ cái)
        String defaultAddr = customer.getDiaChi() != null ? customer.getDiaChi().trim() : "";
        String diaChi;
        while (true) {
            String input = ConsoleHelper.readOptional(defaultAddr.length() >= 5
                    ? "Dia chi giao (5..255 ky tu, Enter = " + defaultAddr + "): "
                    : "Dia chi giao hang (5..255 ky tu): ");
            diaChi = input.isBlank() ? defaultAddr : input.trim();
            if (diaChi.length() >= 5 && diaChi.length() <= 255 && diaChi.matches(".*[\\p{L}].*")) {
                break;
            }
            System.out.println("  [!] Dia chi giao hang phai dai 5..255 ky tu va co ten duong/phuong/quan hop le.");
        }

        // --- MỤC VOUCHER ---
        long tamTinh = calculateCartTotal(cart, variantLookup);
        String appliedVoucherCode = null;
        long soTienGiam = 0;

        List<Voucher> availableVouchers = orderService.getAvailableVouchers();
        if (!availableVouchers.isEmpty()) {
            String vcTopBottom = "+===================================================================================+";
            String vcLine      = "+--------------+---------------------------------------------------+----------------+";
            System.out.println();
            System.out.println(vcTopBottom);
            System.out.printf("| %-81s |%n", "MA GIAM GIA HIEN CO");
            System.out.println(vcLine);
            System.out.printf("| %-12s | %-49s | %14s |%n", "Ma Voucher", "Uu dai / Dieu kien ap dung", "Luot con lai");
            System.out.println(vcLine);
            for (Voucher v : availableVouchers) {
                System.out.printf("| %-12s | %-49s | %9d luot |%n",
                        cutText(v.getMaVoucher(), 12),
                        cutText(v.getMoTa(), 49),
                        v.getSoLuong());
            }
            System.out.println(vcTopBottom);
        }

        while (true) {
            String inputVoucher = ConsoleHelper.readOptional("Nhap ma Voucher (Enter de bo qua): ").trim();
            if (inputVoucher.isEmpty()) {
                break;
            }
            try {
                Voucher validVoucher = orderService.checkVoucher(inputVoucher, tamTinh);
                appliedVoucherCode = validVoucher.getMaVoucher();
                soTienGiam = validVoucher.tinhSoTienGiam(tamTinh);
                System.out.printf("[OK] Ap dung thanh cong ma %s! Ban duoc giam %,d VND.%n",
                        appliedVoucherCode, soTienGiam);
                break;
            } catch (RuntimeException e) {
                System.out.println("[!] " + e.getMessage());
            }
        }

        // --- KHUNG TỔNG KẾT THANH TOÁN ---
        long tongThanhToan = Math.max(0, tamTinh - soTienGiam);
        String sumLine = "+-----------------------------------------------------------------------------------+";
        String giamGiaLabel = (appliedVoucherCode != null)
                ? String.format("Giam gia (Voucher %s):", appliedVoucherCode)
                : "Giam gia:";

        System.out.println();
        System.out.println(sumLine);
        System.out.printf("| %-55s %,21d VND |%n", "Tam tinh:", tamTinh);
        System.out.printf("| %-55s %25s |%n", giamGiaLabel,
                soTienGiam > 0 ? String.format("-%,d VND", soTienGiam) : "0 VND");
        System.out.println(sumLine);
        System.out.printf("| %-55s %,21d VND |%n", "TONG THANH TOAN:", tongThanhToan);
        System.out.println(sumLine);

        String pttt = "COD";
        String ghiChu = ConsoleHelper.readOptional("Ghi chu giao hang (Enter de bo qua): ");

        DonHang created = orderService.placeOrder(customer, tenNhan, sdt, diaChi, pttt, ghiChu, appliedVoucherCode, cart);
        System.out.println("\n[OK] Dat hang thanh cong! Don hang dang cho nhan vien duyet:");
        printOrderReceipt(created);
        cart.clear();
    }

    private void printCart(Map<Integer, Integer> cart, Map<Integer, ChiTietSanPham> variantLookup) {
        String borderTopBottom = "+========================================================================================+";
        String borderLine      = "+--------+---------------------------+--------------+------+--------------+--------------+";

        System.out.println();
        System.out.println(borderTopBottom);
        System.out.printf("| %-86s |%n", "GIO HANG");
        System.out.println(borderLine);
        System.out.printf("| %-6s | %-25s | %-12s | %4s | %12s | %12s |%n",
                "MaCT", "San pham", "Size/Mau", "SL", "Don gia", "Thanh tien");
        System.out.println(borderLine);

        long tongTien = 0;
        for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {
            int maCTSP = entry.getKey();
            int soLuong = entry.getValue();
            ChiTietSanPham ct = variantLookup.get(maCTSP);

            if (ct != null) {
                long donGia = ct.getGiaBan();
                long thanhTien = donGia * soLuong;
                tongTien += thanhTien;

                String tenSP   = cutText(ct.getTenSP(), 25);
                String sizeMau = cutText(ct.getKichCo() + "/" + ct.getMauSac(), 12);

                System.out.printf("| %-6d | %-25s | %-12s | %4d | %,12d | %,12d |%n",
                        maCTSP,
                        tenSP,
                        sizeMau,
                        soLuong,
                        donGia,
                        thanhTien);
            }
        }

        System.out.println(borderLine);
        String tongCongText = String.format("TONG CONG: %,d VND", tongTien);
        System.out.printf("| %86s |%n", tongCongText);
        System.out.println(borderTopBottom);
        System.out.println();
    }

    private long calculateCartTotal(Map<Integer, Integer> cart, Map<Integer, ChiTietSanPham> variantLookup) {
        long total = 0;
        for (Map.Entry<Integer, Integer> entry : cart.entrySet()) {
            ChiTietSanPham ct = variantLookup.get(entry.getKey());
            if (ct != null) {
                total += ct.getGiaBan() * entry.getValue();
            }
        }
        return total;
    }

    private void printOrderReceipt(DonHang dh) {
        String topBottom = "+===================================================================================+";
        String line      = "+-----------------------------------------------------------------------------------+";
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

        String ngayDat = (dh.getNgayDat() != null) ? dh.getNgayDat().format(fmt) : "";
        String col1 = String.format("DON HANG: %-10s | TRANG THAI: %-14s | NGAY DAT: %s",
                dh.getMaCode(), dh.getTrangThai(), ngayDat);
        String col2 = String.format("Khach hang: %-24s | Nguoi nhan: %s",
                cutText(dh.getTenKhachHang(), 24), cutText(dh.getTenNguoiNhan(), 28));
        String col3 = "SDT: " + dh.getSdt();
        String col4 = "Dia chi giao: " + cutText(dh.getDiaChiGiao(), 67);

        System.out.println();
        System.out.println(topBottom);
        System.out.printf("| %-81s |%n", col1);
        System.out.printf("| %-81s |%n", col2);
        System.out.printf("| %-81s |%n", col3);
        System.out.printf("| %-81s |%n", col4);

        if (dh.getNgayDuyet() != null) {
            System.out.printf("| %-81s |%n", "Ngay duyet: " + dh.getNgayDuyet().format(fmt));
        }
        if (dh.getNgayHuy() != null) {
            System.out.printf("| %-81s |%n", "Ngay huy: " + dh.getNgayHuy().format(fmt) + " | Ly do: " + dh.getLyDoHuy());
        }
        if (dh.getGhiChu() != null && !dh.getGhiChu().isBlank()) {
            System.out.printf("| %-81s |%n", "Ghi chu: " + cutText(dh.getGhiChu(), 72));
        }

        System.out.println(line);
        System.out.printf("| %-4s | %-32s | %-15s | %4s | %14s |%n",
                "STT", "San pham", "Size / Mau", "SL", "Thanh tien");
        System.out.println(line);

        int stt = 1;
        long tamTinh = 0;
        if (dh.getChiTietList() != null) {
            for (CtDonHang item : dh.getChiTietList()) {
                tamTinh += item.getThanhTien();
                String tenSP = cutText(String.format("[%s] %s", item.getMaCodeSP(), item.getTenSP()), 32);
                String sizeMau = cutText(item.getKichCo() + " / " + item.getMauSac(), 15);

                System.out.printf("| %-4d | %-32s | %-15s | %4d | %,10d VND |%n",
                        stt++, tenSP, sizeMau, item.getSoLuong(), item.getThanhTien());
            }
        }

        System.out.println(line);
        if (dh.getMaVoucher() != null && !dh.getMaVoucher().isBlank()) {
            System.out.printf("| %-55s %,21d VND |%n", "Tam tinh:", tamTinh);
            String vcText = String.format("Voucher ap dung (%s):", dh.getMaVoucher());
            String giamText = String.format("-%,d VND", dh.getSoTienGiam());
            System.out.printf("| %-55s %25s |%n", vcText, giamText);
        }
        System.out.printf("| %-55s %,21d VND |%n", "TONG TIEN DON HANG:", dh.getTongTien());
        System.out.println(topBottom);
    }

    private String cutText(String s, int maxLen) {
        if (s == null) return "";
        if (s.length() <= maxLen) return s;
        return maxLen <= 3 ? s.substring(0, maxLen) : s.substring(0, maxLen - 3) + "...";
    }

    private void showMyOrders(NguoiDung customer) {
        List<DonHang> orders = orderService.getOrdersByCustomer(customer);
        if (orders.isEmpty()) {
            System.out.println("  Ban chua co don hang nao.");
            return;
        }
        for (DonHang dh : orders) {
            ConsoleHelper.printOrderDetail(dh);
        }
    }

    private void handleCancelOwnOrder(NguoiDung customer) {
        List<DonHang> pendingOrders = orderService.getOrdersByCustomer(customer).stream()
                .filter(dh -> dh.getTrangThai() != null
                        && DonHang.TRANG_THAI_CHO_DUYET.equals(dh.getTrangThai().trim()))
                .toList();
        if (pendingOrders.isEmpty()) {
            System.out.println("  [!] Ban khong co don hang nao dang o trang thai 'Cho duyet' de huy.");
            return;
        }
        System.out.println("\n--- DANH SACH DON HANG CUA BAN DANG CHO DUYET (" + pendingOrders.size() + " don) ---");
        for (DonHang dh : pendingOrders) {
            ConsoleHelper.printOrderDetail(dh);
        }
        String code = ConsoleHelper.readNonEmpty("Nhap MaCode hoac MaDH don hang can huy (VD: DH005, nhap 0 de quay lai): ").trim();
        if ("0".equals(code)) {
            System.out.println("  Da quay lai menu truoc.");
            return;
        }
        String lyDo = ConsoleHelper.readVietnameseText("Ly do huy don: ", 3, 255);
        orderService.cancelOwnPendingOrder(customer, code, lyDo);
        System.out.println("  [OK] Da huy don hang " + code + ".");
    }
}