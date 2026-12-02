package com.vstyleshop.ui;

import com.vstyleshop.model.*;
import com.vstyleshop.service.AuthorizationException;
import com.vstyleshop.service.BusinessException;
import com.vstyleshop.service.OrderService;
import com.vstyleshop.service.ProductService;
import java.util.*;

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
        for (LoaiSanPham c : cats) {
            System.out.printf("  %d. %s%n", c.getMaLoai(), c.getTenLoai());
        }
        String catRaw = ConsoleHelper.readOptional("Nhap MaLoai can loc (Enter de bo qua): ");
        Integer maLoai = null;
        if (!catRaw.isEmpty()) {
            try {
                maLoai = Integer.parseInt(catRaw);
            } catch (NumberFormatException e) {
                System.out.println("  [!] MaLoai phai la so nguyen.");
                return;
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
            if (ct.getSoLuongTon() <= 0) {
                System.out.println("  [!] Bien the nay da het hang!");
                continue;
            }
            int alreadyInCart = cart.getOrDefault(maCTSP, 0);
            int remain = ct.getSoLuongTon() - alreadyInCart;
            if (remain <= 0) {
                System.out.println("  [!] Ban da chon toi da so luong ton kho cua bien the nay!");
                continue;
            }
            int qty = ConsoleHelper.readIntInRange(
                    String.format("Nhap so luong cho %s (%s/%s, con co the mua %d): ",
                            ct.getTenSP(), ct.getKichCo(), ct.getMauSac(), remain),
                    1, remain);
            cart.put(maCTSP, alreadyInCart + qty);
            System.out.println("  [+] Da them vao gio hang (tong SL: " + cart.get(maCTSP) + ").");
        }

        if (cart.isEmpty()) {
            System.out.println("  Gio hang trong, da huy thao tac dat mua.");
            return;
        }

        System.out.println("\n--- THONG TIN NHAN HANG & THANH TOAN ---");
        String tenNhan = ConsoleHelper.readOptional("Ten nguoi nhan (Enter = " + customer.getHoTen() + "): ");
        if (tenNhan.isBlank()) {
            tenNhan = customer.getHoTen();
        }
        String sdt = ConsoleHelper.readOptional("SDT nhan hang (Enter = " + customer.getSdt() + "): ");
        if (sdt.isBlank()) {
            sdt = customer.getSdt();
        }
        String defaultAddr = customer.getDiaChi() != null ? customer.getDiaChi().trim() : "";
        String diaChi;
        while (true) {
            String input = ConsoleHelper.readOptional(defaultAddr.length() >= 5
                    ? "Dia chi giao (5..255 ky tu, Enter = " + defaultAddr + "): "
                    : "Dia chi giao hang (5..255 ky tu): ");
            diaChi = input.isBlank() ? defaultAddr : input;
            if (diaChi.trim().length() >= 5 && diaChi.trim().length() <= 255) {
                break;
            }
            System.out.println("  [!] Dia chi giao hang phai dai 5..255 ky tu.");
        }

        System.out.println("Phuong thuc thanh toan: 1. COD | 2. Chuyen khoan");
        int ptChoice = ConsoleHelper.readIntInRange("Chon (1/2): ", 1, 2);
        String pttt = ptChoice == 2 ? DonHang.PTTT_CHUYEN_KHOAN : DonHang.PTTT_COD;
        String ghiChu = ConsoleHelper.readOptional("Ghi chu giao hang (Enter de bo qua): ");

        DonHang created = orderService.placeOrder(customer, tenNhan, sdt, diaChi, pttt, ghiChu, cart);
        System.out.println("\n  [OK] Dat hang thanh cong! Don hang dang cho nhan vien duyet:");
        ConsoleHelper.printOrderDetail(created);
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
        List<DonHang> orders = orderService.getOrdersByCustomer(customer);
        if (orders.isEmpty()) {
            System.out.println("  Ban chua co don hang nao.");
            return;
        }
        boolean hasPending = false;
        for (DonHang dh : orders) {
            ConsoleHelper.printOrderDetail(dh);
            if (DonHang.TRANG_THAI_CHO_DUYET.equals(dh.getTrangThai())) {
                hasPending = true;
            }
        }
        if (!hasPending) {
            System.out.println("  [!] Ban khong co don hang nao dang o trang thai 'Cho duyet' de huy.");
            return;
        }
        String code = ConsoleHelper.readLookupKey("Nhap MaCode hoac MaDH don hang can huy (VD: DH005): ");
        String lyDo = ConsoleHelper.readVietnameseText("Ly do huy don: ", 3, 255);
        orderService.cancelOwnPendingOrder(customer, code, lyDo);
        System.out.println("  [OK] Da huy don hang " + code + ".");
    }
}
