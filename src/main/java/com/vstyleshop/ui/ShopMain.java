package com.vstyleshop.ui;

import com.vstyleshop.config.DatabaseConnection;
import com.vstyleshop.model.NguoiDung;
import com.vstyleshop.model.VaiTro;
import com.vstyleshop.service.AuthService;
import com.vstyleshop.service.AuthorizationException;
import com.vstyleshop.service.BusinessException;
import com.vstyleshop.service.OrderService;
import com.vstyleshop.service.ProductService;
import com.vstyleshop.service.ReportService;

/** Entry-point độc lập 2: Cửa sổ Mua & Bán hàng V-Style Shop (Khách hàng A3 & Nhân viên bán hàng A4). */
public class ShopMain {
    public static void main(String[] args) {
        ConsoleHelper.configureUtf8Console();
        AuthService authService = new AuthService();
        ProductService productService = new ProductService();
        OrderService orderService = new OrderService();
        ReportService reportService = new ReportService();

        CustomerMenu customerMenu = new CustomerMenu(productService, orderService);
        StaffMenu staffMenu = new StaffMenu(productService, orderService, reportService);

        try {
            while (true) {
                System.out.println("\n+-----------------------------------------------------+");
                System.out.println("|       V-STYLE SHOP - CUA HANG QUAN AO (PHAN A)      |");
                System.out.println("+-----------------------------------------------------+");
                System.out.println("|  [1] Dang nhap (Khach hang / Nhan vien ban hang)    |");
                System.out.println("|  [2] Dang ky tai khoan Khach hang moi               |");
                System.out.println("|  [3] Xem nhanh danh muc quan ao                     |");
                System.out.println("|  [0] Thoat chuong trinh                             |");
                System.out.println("+-----------------------------------------------------+");

                String choice = ConsoleHelper.readNonEmpty("Chon: ");
                switch (choice) {
                    case "1" -> {
                        String user = ConsoleHelper.readNonEmpty("Ten dang nhap: ");
                        String pass = ConsoleHelper.readNonEmpty("Mat khau: ");
                        try {
                            NguoiDung account = authService.loginForShop(user, pass);
                            if (account.getMaVaiTro() == VaiTro.NHAN_VIEN) {
                                staffMenu.show(account);
                            } else {
                                customerMenu.show(account);
                            }
                        } catch (AuthorizationException | BusinessException e) {
                            System.out.println("  [TU CHOI] " + e.getMessage());
                        }
                    }
                    case "2" -> handleRegister(authService);
                    case "3" -> {
                        try {
                            ConsoleHelper.printProductsTable(productService.listProducts(true));
                        } catch (BusinessException e) {
                            System.out.println("  [LOI] " + e.getMessage());
                        }
                    }
                    case "0" -> {
                        System.out.println("Tam biet! Hen gap lai tai V-Style Shop.");
                        return;
                    }
                    default -> System.out.println("  [!] Lua chon khong hop le!");
                }
            }
        } catch (ConsoleHelper.InputClosedException ignored) {
            System.out.println("\nKet thuc phien lam viec V-Style Shop.");
        } finally {
            DatabaseConnection.closePool();
        }
    }

    private static void handleRegister(AuthService authService) {
        System.out.println("\n--- DANG KY TAI KHOAN KHACH HANG ---");
        String username = ConsoleHelper.readCode("Ten dang nhap moi: ");
        String password = ConsoleHelper.readPassword("Mat khau (>= 4 ky tu, khong khoang trang): ");
        String hoTen = ConsoleHelper.readVietnameseText("Ho va ten: ", 2, 100);
        String sdt = ConsoleHelper.readPhone("So dien thoai: ");
        String email = ConsoleHelper.readOptional("Email (Enter de bo qua): ");
        String diaChi = ConsoleHelper.readOptional("Dia chi (Enter de bo qua): ");

        try {
            NguoiDung created = authService.registerCustomer(username, password, hoTen, sdt, email, diaChi);
            System.out.println("  [OK] Dang ky thanh cong tai khoan '" + created.getTenDangNhap() + "'! Hay chon [1] de dang nhap.");
        } catch (BusinessException e) {
            System.out.println("  [LOI] " + e.getMessage());
        }
    }
}
