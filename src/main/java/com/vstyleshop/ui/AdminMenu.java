package com.vstyleshop.ui;

import com.vstyleshop.model.NguoiDung;
import com.vstyleshop.model.VaiTro;
import com.vstyleshop.service.AdminUserService;
import com.vstyleshop.service.AuthorizationException;
import com.vstyleshop.service.BusinessException;
import java.util.List;

/** Giao diện quản trị người dùng tách biệt hoàn toàn (chỉ dành cho Admin — II.2). */
public class AdminMenu {
    private final AdminUserService adminUserService;

    public AdminMenu(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    public void show(NguoiDung admin) {
        while (true) {
            final int menuW = 71;
            System.out.println("\n+=======================================================================+");
            System.out.println(ConsoleHelper.boxLine("    HE THONG QUAN TRI ADMIN V-STYLE SHOP  |  Xin chao: "
                    + ConsoleHelper.cut(admin.getHoTen(), 15), menuW));
            System.out.println("+=======================================================================+");
            System.out.println(ConsoleHelper.boxLine("  [1] Xem danh sach tai khoan nguoi dung", menuW));
            System.out.println(ConsoleHelper.boxLine("  [2] Them tai khoan nguoi dung moi", menuW));
            System.out.println(ConsoleHelper.boxLine("  [3] Sua thong tin tai khoan", menuW));
            System.out.println(ConsoleHelper.boxLine("  [4] Phan quyen / Khoa - Mo khoa tai khoan", menuW));
            System.out.println(ConsoleHelper.boxLine("  [5] Xoa tai khoan nguoi dung", menuW));
            System.out.println(ConsoleHelper.boxLine("  [0] Dang xuat", menuW));
            System.out.println("+=======================================================================+");

            String choice = ConsoleHelper.readNonEmpty("Chon chuc nang Admin: ");
            try {
                switch (choice) {
                    case "1" -> showUsers(admin);
                    case "2" -> handleCreateUser(admin);
                    case "3" -> handleEditUser(admin);
                    case "4" -> handleRoleAndStatus(admin);
                    case "5" -> handleDeleteUser(admin);
                    case "0" -> {
                        System.out.println("Da dang xuat khoi giao dien Admin.");
                        return;
                    }
                    default -> System.out.println("  [!] Lua chon khong hop le!");
                }
            } catch (BusinessException | AuthorizationException e) {
                System.out.println("  [LOI] " + e.getMessage());
            }
        }
    }

    private void showUsers(NguoiDung admin) {
        final int w = 120;
        List<NguoiDung> users = adminUserService.listUsers(admin);
        String line = "+" + "-".repeat(w) + "+";
        System.out.println("\n" + line);
        System.out.println(ConsoleHelper.boxLine(
                " MaND | TenDangNhap     | Ho va ten            | SDT             | Email                 | Vai tro         | Trang thai", w));
        System.out.println(line);
        for (NguoiDung u : users) {
            System.out.println(ConsoleHelper.boxLine(String.format(" %-4d | %-15s | %-20s | %-15s | %-21s | %-15s | %s",
                    u.getMaND(),
                    ConsoleHelper.cut(u.getTenDangNhap(), 15),
                    ConsoleHelper.cut(u.getHoTen(), 20),
                    ConsoleHelper.cut(u.getSdt(), 15),
                    ConsoleHelper.cut(u.getEmail() != null ? u.getEmail() : "-", 21),
                    ConsoleHelper.cut(u.getTenVaiTro(), 15),
                    u.isTrangThai() ? "Hoat dong" : "Da khoa"), w));
        }
        System.out.println(line);
    }

    private void handleCreateUser(NguoiDung admin) {
        System.out.println("\n--- THEM TAI KHOAN MOI ---");
        String username = ConsoleHelper.readCode("Ten dang nhap: ");
        String password = ConsoleHelper.readPassword("Mat khau (>= 4 ky tu, khong khoang trang): ");
        String hoTen = ConsoleHelper.readVietnameseText("Ho va ten: ", 2, 100);
        String sdt = ConsoleHelper.readPhone("So dien thoai (9..15 so): ");
        String email = ConsoleHelper.readOptional("Email (Enter de bo qua): ");
        String diaChi = ConsoleHelper.readOptional("Dia chi (Enter de bo qua): ");
        int role = chooseRole(admin);

        NguoiDung created = adminUserService.createUser(admin, username, password, hoTen, sdt, email, diaChi, role);
        System.out.println("  [OK] Da tao tai khoan MaND=" + created.getMaND()
                + " (" + created.getTenDangNhap() + " - " + created.getTenVaiTro() + ")");
    }

    private void handleEditUser(NguoiDung admin) {
        showUsers(admin);
        int targetId = ConsoleHelper.readPositiveInt("Nhap MaND can sua thong tin: ");
        NguoiDung existing = adminUserService.findUserById(admin, targetId).orElse(null);
        if (existing == null) {
            System.out.println("  [!] Khong tim thay nguoi dung co MaND = " + targetId);
            return;
        }
        System.out.println("  Dang sua tai khoan: " + existing.getTenDangNhap() + " (" + existing.getHoTen() + ")");
        String hoTen = ConsoleHelper.readVietnameseText("Ho ten moi: ", 2, 100);
        String sdt = ConsoleHelper.readPhone("SDT moi: ");
        String email = ConsoleHelper.readOptional("Email moi (Enter de de trong): ");
        String diaChi = ConsoleHelper.readOptional("Dia chi moi (Enter de de trong): ");
        String newPass = ConsoleHelper.readOptional("Mat khau moi (Enter neu khong doi): ");

        adminUserService.updateUserProfile(admin, targetId, hoTen, sdt, email, diaChi,
                newPass.isBlank() ? null : newPass);
        System.out.println("  [OK] Da cap nhat thong tin tai khoan MaND=" + targetId);
    }

    private void handleRoleAndStatus(NguoiDung admin) {
        showUsers(admin);
        int targetId = ConsoleHelper.readPositiveInt("Nhap MaND can phan quyen / khoa mo: ");
        int newRole = chooseRole(admin);
        boolean active = ConsoleHelper.readYesNo("Trang thai hoat dong? (y = Mo / n = Khoa): ");

        adminUserService.updateRoleAndStatus(admin, targetId, newRole, active);
        System.out.println("  [OK] Da cap nhat quyen & trang thai cho MaND=" + targetId);
    }

    private void handleDeleteUser(NguoiDung admin) {
        showUsers(admin);
        int targetId = ConsoleHelper.readPositiveInt("Nhap MaND can xoa: ");
        if (!ConsoleHelper.readYesNo("Xac nhan xoa tai khoan MaND=" + targetId + "? (y/n): ")) {
            System.out.println("  Da huy thao tac xoa.");
            return;
        }
        adminUserService.deleteUser(admin, targetId);
        System.out.println("  [OK] Da xoa tai khoan MaND=" + targetId);
    }

    private int chooseRole(NguoiDung admin) {
        List<VaiTro> roles = adminUserService.listRoles(admin);
        System.out.println("Chon vai tro:");
        for (VaiTro vt : roles) {
            System.out.printf("  %d. %s%n", vt.getMaVaiTro(), vt.getTenVaiTro());
        }
        return ConsoleHelper.readIntInRange("Nhap MaVaiTro (1..3): ", VaiTro.ADMIN, VaiTro.KHACH_HANG);
    }
}
