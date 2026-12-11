package com.vstyleshop.ui;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.vstyleshop.model.NguoiDung;
import com.vstyleshop.model.VaiTro;
import com.vstyleshop.service.AdminUserService;
import com.vstyleshop.service.AuthorizationException;
import com.vstyleshop.service.BusinessException;

/** Giao dien quan tri nguoi dung tach biet hoan toan (chi danh cho Admin). */
public class AdminMenu {
    private static final String EMAIL_REGEX = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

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
            System.out.println(ConsoleHelper.boxLine("  [4] Phan quyen (Vai tro) & Khoa / Mo khoa tai khoan", menuW));
            System.out.println(ConsoleHelper.boxLine("  [5] Xoa tai khoan nguoi dung", menuW));
            System.out.println(ConsoleHelper.boxLine("  [6] Tim kiem / Loc tai khoan", menuW));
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
                    case "6" -> handleSearchUsers(admin);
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
        printUserTable(adminUserService.listUsers(admin));
    }

    private void printUserTable(List<NguoiDung> users) {
        final int w = 120;
        String line = "+" + "-".repeat(w) + "+";
        System.out.println("\n" + line);
        System.out.println(ConsoleHelper.boxLine(
                " MaND | TenDangNhap     | Ho va ten            | SDT             | Email                 | Vai tro         | Trang thai", w));
        System.out.println(line);
        if (users.isEmpty()) {
            System.out.println(ConsoleHelper.boxLine("  (Khong co tai khoan nao phu hop)", w));
        } else {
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
        }
        System.out.println(line);
        System.out.println("  Tong cong: " + users.size() + " tai khoan.");
    }

    private void handleCreateUser(NguoiDung admin) {
        System.out.println("\n--- THEM TAI KHOAN MOI ---");
        String username = ConsoleHelper.readCode("Ten dang nhap: ");
        String password = ConsoleHelper.readPassword("Mat khau (>= 4 ky tu, khong khoang trang): ");
        String hoTen = ConsoleHelper.readVietnameseText("Ho va ten: ", 2, 100);
        String sdt = ConsoleHelper.readPhone("So dien thoai: ");
        String email = readOptionalEmail("Email (Enter de bo qua): ");
        String diaChi = ConsoleHelper.readOptional("Dia chi (Enter de bo qua): ");
        int role = chooseRole(admin, false);

        NguoiDung created = adminUserService.createUser(admin, username, password, hoTen, sdt, email, diaChi, role);
        System.out.println("  [OK] Da tao tai khoan MaND=" + created.getMaND()
                + " (" + created.getTenDangNhap() + " - " + created.getTenVaiTro() + ")");
    }

    private String readOptionalEmail(String prompt) {
        while (true) {
            String email = ConsoleHelper.readOptional(prompt).trim();
            if (email.isEmpty()) {
                return "";
            }
            if (email.length() > 100) {
                System.out.println("  [!] Email toi da 100 ky tu. Vui long nhap lai.");
                continue;
            }
            if (!email.matches(EMAIL_REGEX)) {
                System.out.println("  [!] Dinh dang email khong hop le (vi du: ten@gmail.com). Vui long nhap lai.");
                continue;
            }
            return email;
        }
    }

    private void handleEditUser(NguoiDung admin) {
        showUsers(admin);
        int targetId = ConsoleHelper.readPositiveInt("Nhap MaND can sua thong tin: ");
        NguoiDung existing = adminUserService.findUserById(admin, targetId).orElse(null);
        if (existing == null) {
            System.out.println("  [!] Khong tim thay nguoi dung co MaND = " + targetId);
            return;
        }
        System.out.println("  Dang sua tai khoan: " + existing.getTenDangNhap() + " (Enter de giu gia tri hien tai)");

        String hoTenInput = ConsoleHelper.readOptional("Ho ten moi [" + existing.getHoTen() + "]: ");
        String hoTen = hoTenInput.isBlank() ? existing.getHoTen() : hoTenInput;

        String sdtInput = ConsoleHelper.readOptional("SDT moi [" + existing.getSdt() + "]: ");
        String sdt = sdtInput.isBlank() ? existing.getSdt() : sdtInput;

        String oldEmail = existing.getEmail() != null ? existing.getEmail() : "";
        String emailInput = ConsoleHelper.readOptional("Email moi [" + (oldEmail.isEmpty() ? "Trong" : oldEmail) + "]: ");
        String email = "-".equals(emailInput) ? "" : (emailInput.isBlank() ? oldEmail : emailInput);

        String oldDiaChi = existing.getDiaChi() != null ? existing.getDiaChi() : "";
        String diaChiInput = ConsoleHelper.readOptional("Dia chi moi [" + (oldDiaChi.isEmpty() ? "Trong" : oldDiaChi) + "]: ");
        String diaChi = "-".equals(diaChiInput) ? "" : (diaChiInput.isBlank() ? oldDiaChi : diaChiInput);

        String newPass = readOptionalPassword("Mat khau moi (Enter neu khong doi): ");

        adminUserService.updateUserProfile(admin, targetId, hoTen, sdt, email, diaChi, newPass);
        System.out.println("  [OK] Da cap nhat thong tin tai khoan MaND=" + targetId);
    }

    private void handleRoleAndStatus(NguoiDung admin) {
        List<NguoiDung> staffAndAdmins = adminUserService.listUsers(admin).stream()
                .filter(u -> u.getMaVaiTro() != VaiTro.KHACH_HANG)
                .toList();
        printUserTable(staffAndAdmins);

        int targetId = ConsoleHelper.readPositiveInt("Nhap MaND can phan quyen / khoa mo: ");
        NguoiDung existing = staffAndAdmins.stream()
                .filter(u -> u.getMaND() == targetId)
                .findFirst()
                .orElse(null);
        if (existing == null) {
            System.out.println("  [!] Khong tim thay tai khoan Admin/Nhan vien co MaND = " + targetId);
            return;
        }
        System.out.printf("  Hien tai: %s | Vai tro: %s | Trang thai: %s%n",
                existing.getTenDangNhap(),
                existing.getTenVaiTro(),
                existing.isTrangThai() ? "Hoat dong" : "Da khoa");

        int newRole = chooseRole(admin, true);
        boolean active = ConsoleHelper.readYesNo("Trang thai hoat dong? (y = Mo / n = Khoa): ");

        adminUserService.updateRoleAndStatus(admin, targetId, newRole, active);
        NguoiDung updated = adminUserService.findUserById(admin, targetId).orElse(existing);
        System.out.printf("  [OK] Da cap nhat MaND=%d -> Vai tro: %s | Trang thai: %s%n",
                targetId, updated.getTenVaiTro(), updated.isTrangThai() ? "Hoat dong" : "Da khoa");
    }

    private void handleDeleteUser(NguoiDung admin) {
        showUsers(admin);
        String rawIds = ConsoleHelper.readNonEmpty("Nhap MaND can xoa (1 so hoac nhieu so cach nhau dau phay, VD: 4 hoac 4, 5): ");
        Set<Integer> targetIds = parseTargetIds(rawIds);
        if (targetIds.isEmpty()) {
            System.out.println("  [!] Danh sach MaND khong hop le (phai la so nguyen duong).");
            return;
        }

        List<NguoiDung> foundUsers = new ArrayList<>();
        for (int id : targetIds) {
            NguoiDung existing = adminUserService.findUserById(admin, id).orElse(null);
            if (existing == null) {
                System.out.println("  [!] Khong tim thay nguoi dung co MaND = " + id);
            } else {
                foundUsers.add(existing);
            }
        }
        if (foundUsers.isEmpty()) {
            return;
        }

        String summary = foundUsers.stream()
                .map(u -> u.getTenDangNhap() + " (MaND=" + u.getMaND() + ")")
                .reduce((a, b) -> a + ", " + b)
                .orElse("");
        if (!ConsoleHelper.readYesNo("Xac nhan xoa " + foundUsers.size() + " tai khoan: " + summary + "? (y/n): ")) {
            System.out.println("  Da huy thao tac xoa.");
            return;
        }

        int deletedCount = 0;
        for (NguoiDung u : foundUsers) {
            try {
                adminUserService.deleteUser(admin, u.getMaND());
                System.out.println("  [OK] Da xoa tai khoan MaND=" + u.getMaND() + " (" + u.getTenDangNhap() + ")");
                deletedCount++;
            } catch (BusinessException | AuthorizationException e) {
                System.out.println("  [LOI] MaND=" + u.getMaND() + " (" + u.getTenDangNhap() + "): " + e.getMessage());
            }
        }
        System.out.println("  Hoan tat: da xoa " + deletedCount + "/" + foundUsers.size() + " tai khoan da chon.");
    }

    private Set<Integer> parseTargetIds(String rawIds) {
        Set<Integer> ids = new LinkedHashSet<>();
        String[] parts = rawIds.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                return Set.of();
            }
            try {
                int id = Integer.parseInt(trimmed);
                if (id <= 0) {
                    return Set.of();
                }
                ids.add(id);
            } catch (NumberFormatException e) {
                return Set.of();
            }
        }
        return ids;
    }

    private void handleSearchUsers(NguoiDung admin) {
        System.out.println("\n--- TIM KIEM / LOC TAI KHOAN ---");
        String keyword = ConsoleHelper.readOptional("Tu khoa (Ten dang nhap / Ho ten / SDT - Enter de bo qua): ")
                .toLowerCase(Locale.ROOT);
        int roleFilter = ConsoleHelper.readIntInRange("Loc theo vai tro (0=Tat ca, 1=Admin, 2=Nhan vien): ", 0, 2);
        int statusFilter = ConsoleHelper.readIntInRange("Loc theo trang thai (0=Tat ca, 1=Hoat dong, 2=Da khoa): ", 0, 2);

        List<NguoiDung> filtered = adminUserService.listUsers(admin).stream()
                .filter(u -> roleFilter == 0 || u.getMaVaiTro() == roleFilter)
                .filter(u -> statusFilter == 0 || (statusFilter == 1 && u.isTrangThai()) || (statusFilter == 2 && !u.isTrangThai()))
                .filter(u -> keyword.isEmpty()
                        || u.getTenDangNhap().toLowerCase(Locale.ROOT).contains(keyword)
                        || u.getHoTen().toLowerCase(Locale.ROOT).contains(keyword)
                        || u.getSdt().contains(keyword))
                .toList();

        printUserTable(filtered);
    }

    private String readOptionalPassword(String prompt) {
        while (true) {
            String pass = ConsoleHelper.readOptional(prompt);
            if (pass.isEmpty()) {
                return null;
            }
            if (pass.contains(" ") || pass.length() < 4 || pass.length() > 100) {
                System.out.println("  [!] Mat khau moi phai dai 4..100 ky tu va khong chua khoang trang.");
                continue;
            }
            return pass;
        }
    }

    private int chooseRole(NguoiDung admin, boolean allowCustomer) {
        List<VaiTro> roles = adminUserService.listRoles(admin).stream()
                .filter(vt -> allowCustomer || vt.getMaVaiTro() != VaiTro.KHACH_HANG)
                .toList();
        System.out.println("Chon vai tro:");
        for (VaiTro vt : roles) {
            System.out.printf("  %d. %s%n", vt.getMaVaiTro(), vt.getTenVaiTro());
        }
        int maxRole = allowCustomer ? VaiTro.KHACH_HANG : VaiTro.NHAN_VIEN;
        return ConsoleHelper.readIntInRange("Nhap MaVaiTro (" + VaiTro.ADMIN + ".." + maxRole + "): ",
                VaiTro.ADMIN, maxRole);
    }
}