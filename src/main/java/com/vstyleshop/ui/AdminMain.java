package com.vstyleshop.ui;

import com.vstyleshop.config.DatabaseConnection;
import com.vstyleshop.model.NguoiDung;
import com.vstyleshop.service.AdminUserService;
import com.vstyleshop.service.AuthService;
import com.vstyleshop.service.AuthorizationException;
import com.vstyleshop.service.BusinessException;

/** Entry-point độc lập 1: Cửa sổ Quản trị viên Admin tách biệt với Nhân viên/Khách hàng (3A). */
public class AdminMain {
    public static void main(String[] args) {
        ConsoleHelper.configureUtf8Console();
        AuthService authService = new AuthService();
        AdminMenu adminMenu = new AdminMenu(new AdminUserService());

        try {
            while (true) {
                System.out.println("\n+-----------------------------------------------+");
                System.out.println("|   V-STYLE SHOP - CONG QUAN TRI ADMIN          |");
                System.out.println("+-----------------------------------------------+");
                System.out.println("|  [1] Dang nhap tai khoan Admin                |");
                System.out.println("|  [0] Thoat chuong trinh                       |");
                System.out.println("+-----------------------------------------------+");

                String choice = ConsoleHelper.readNonEmpty("Chon: ");
                switch (choice) {
                    case "1" -> {
                        String user = ConsoleHelper.readNonEmpty("Ten dang nhap Admin: ");
                        String pass = ConsoleHelper.readNonEmpty("Mat khau: ");
                        try {
                            NguoiDung admin = authService.loginForAdmin(user, pass);
                            adminMenu.show(admin);
                        } catch (AuthorizationException | BusinessException e) {
                            System.out.println("  [TU CHOI] " + e.getMessage());
                        }
                    }
                    case "0" -> {
                        System.out.println("Tam biet!");
                        return;
                    }
                    default -> System.out.println("  [!] Lua chon khong hop le!");
                }
            }
        } catch (ConsoleHelper.InputClosedException ignored) {
            System.out.println("\nKet thuc phien lam viec Admin.");
        } finally {
            DatabaseConnection.closePool();
        }
    }
}
