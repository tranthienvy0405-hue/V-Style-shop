package com.vstyleshop.ui;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

import com.vstyleshop.model.ChiTietSanPham;
import com.vstyleshop.model.CtDonHang;
import com.vstyleshop.model.DonHang;
import com.vstyleshop.model.SanPham;

/** Tiện ích nhập/xuất Console UTF-8 và hiển thị bảng ASCII cho V-Style Shop. */
public final class ConsoleHelper {
    private static final Scanner SCANNER = new Scanner(System.in, StandardCharsets.UTF_8);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** Ngoại lệ nội bộ để thoát vòng lặp menu an toàn khi luồng nhập stdin kết thúc (EOF). */
    public static final class InputClosedException extends RuntimeException {
        public InputClosedException() {
            super("Ket thuc luong nhap.");
        }
    }

    private ConsoleHelper() {
    }

    public static void configureUtf8Console() {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(System.err, true, StandardCharsets.UTF_8));
    }

    private static String nextLineRaw() {
        if (!SCANNER.hasNextLine()) {
            throw new InputClosedException();
        }
        return sanitizeLine(SCANNER.nextLine());
    }

    public static String sanitizeLine(String raw) {
        return raw == null ? "" : raw.replace("\uFEFF", "").trim();
    }

    public static String readNonEmpty(String prompt) {
        while (true) {
            System.out.print(prompt);
            String val = nextLineRaw();
            if (!val.isEmpty()) {
                return val;
            }
            System.out.println("  [!] Khong duoc bo trong! Vui long nhap lai.");
        }
    }

    public static String readOptional(String prompt) {
        System.out.print(prompt);
        return nextLineRaw();
    }

    public static String readCode(String prompt) {
        while (true) {
            String code = readNonEmpty(prompt);
            if (code.matches("[A-Za-z0-9_.-]{2,50}")) {
                return code;
            }
            System.out.println("  [!] Ma chi gom chu, so, '-', '_', '.' (dai 2..50 ky tu, khong khoang trang).");
        }
    }

    public static String readLookupKey(String prompt) {
        while (true) {
            String key = readNonEmpty(prompt);
            if (key.matches("[A-Za-z0-9_.-]{1,50}")) {
                return key;
            }
            System.out.println("  [!] Ma hoac ID chi gom chu, so, '-', '_', '.' (dai 1..50 ky tu, khong khoang trang).");
        }
    }

    public static String readVietnameseText(String prompt, int minLen, int maxLen) {
        while (true) {
            String text = readNonEmpty(prompt);
            if (text.length() < minLen || text.length() > maxLen) {
                System.out.printf("  [!] Do dai phai tu %d den %d ky tu.%n", minLen, maxLen);
                continue;
            }
            if (!text.matches(".*[\\p{L}\\p{N}].*")) {
                System.out.println("  [!] Chuoi phai chua it nhat mot ky tu chu hoac so hop le.");
                continue;
            }
            return text;
        }
    }

    public static String readPassword(String prompt) {
        while (true) {
            String pass = readNonEmpty(prompt);
            if (pass.contains(" ") || pass.length() < 4) {
                System.out.println("  [!] Mat khau phai >= 4 ky tu va khong chua khoang trang.");
                continue;
            }
            return pass;
        }
    }

    public static String readPhone(String prompt) {
        while (true) {
            String sdt = readNonEmpty(prompt);
            if (sdt.matches("0\\d{9}")) {
                return sdt;
            }
            System.out.println("  [!] So dien thoai phai bat dau bang so 0 va co dung 10 chu so.");
        }
    }

    public static int readIntInRange(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String raw = nextLineRaw();
            try {
                int val = Integer.parseInt(raw);
                if (val < min || val > max) {
                    System.out.printf("  [!] Gia tri phai trong khoang [%d .. %d].%n", min, max);
                    continue;
                }
                return val;
            } catch (NumberFormatException e) {
                System.out.println("  [!] Vui long nhap dung so nguyen.");
            }
        }
    }

    public static int readPositiveInt(String prompt) {
        return readIntInRange(prompt, 1, 1_000_000);
    }

    public static long readPrice(String prompt) {
        while (true) {
            System.out.print(prompt);
            String raw = nextLineRaw().replace(",", "").replace(".", "");
            try {
                long val = Long.parseLong(raw);
                if (val <= 0 || val > 1_000_000_000L) {
                    System.out.println("  [!] Gia ban phai > 0 va <= 1,000,000,000 VND.");
                    continue;
                }
                return val;
            } catch (NumberFormatException e) {
                System.out.println("  [!] Gia tien khong hop le (VD: 299000).");
            }
        }
    }

    public static Long readOptionalFilterPrice(String prompt) {
        while (true) {
            System.out.print(prompt);
            String raw = nextLineRaw().replace(",", "").replace(".", "");
            if (raw.isEmpty()) {
                return null;
            }
            try {
                long val = Long.parseLong(raw);
                if (val < 0) {
                    System.out.println("  [!] Moc gia phai >= 0.");
                    continue;
                }
                return val;
            } catch (NumberFormatException e) {
                System.out.println("  [!] Vui long nhap so hop le hoac Enter de bo qua.");
            }
        }
    }

    public static String readClothingSize(String prompt) {
        while (true) {
            String size = readNonEmpty(prompt).toUpperCase(Locale.ROOT);
            if (ChiTietSanPham.VALID_SIZES.contains(size)) {
                return size;
            }
            System.out.println("  [!] Kich co chi nhan: S, M, L, XL, XXL.");
        }
    }

    public static boolean readYesNo(String prompt) {
        while (true) {
            String ans = readNonEmpty(prompt);
            if ("y".equalsIgnoreCase(ans) || "yes".equalsIgnoreCase(ans)) {
                return true;
            }
            if ("n".equalsIgnoreCase(ans) || "no".equalsIgnoreCase(ans)) {
                return false;
            }
            System.out.println("  [!] Chi duoc nhap 'y' hoac 'n'.");
        }
    }

    public static LocalDate readDate(String prompt) {
        while (true) {
            String raw = readNonEmpty(prompt);
            try {
                return LocalDate.parse(raw, DATE_FMT);
            } catch (DateTimeParseException e) {
                System.out.println("  [!] Sai dinh dang ngay! Vui long nhap dd/MM/yyyy (VD: 10/11/2026).");
            }
        }
    }

    public static String formatVnd(long amount) {
        return String.format(Locale.US, "%,d VND", amount);
    }

    public static void printProductsTable(List<SanPham> products) {
        final int w = 104;
        String line = "+" + "-".repeat(w) + "+";
        System.out.println("\n" + line);
        System.out.println(boxLine(" MA     | TEN SAN PHAM                 | LOAI          |           GIA BAN | TRANG THAI | TON BIEN THE ", w));
        System.out.println(line);
        if (products.isEmpty()) {
            System.out.println(boxLine("  (Khong co san pham nao phu hop)", w));
            System.out.println(line);
            return;
        }
        for (SanPham sp : products) {
            int tongKhaDung = sp.getChiTietList().stream().mapToInt(ChiTietSanPham::getSoLuongKhaDung).sum();
            System.out.println(boxLine(String.format(" %-6s | %-28s | %-13s | %17s | %-10s | Kha dung: %-3d",
                    cut(sp.getMaCode(), 6),
                    cut(sp.getTenSP(), 28),
                    cut(sp.getTenLoai(), 13),
                    formatVnd(sp.getGiaBan()),
                    sp.isTrangThai() ? "Dang ban" : "Ngung ban",
                    tongKhaDung), w));
            if (sp.getChiTietList().isEmpty()) {
                System.out.println(boxLine("       -> (Chua co chi tiet Size/Mau)", w));
            } else {
                for (ChiTietSanPham ct : sp.getChiTietList()) {
                    System.out.println(boxLine(String.format("       -> [MaCTSP=%-4d] Size: %-3s | Mau: %-16s | Kha dung: %-3d ",
                            ct.getMaCTSP(), cut(ct.getKichCo(), 3), cut(ct.getMauSac(), 16),
                            ct.getSoLuongKhaDung()), w));
                }
            }
            System.out.println(line);
        }
    }

    public static void printOrderDetail(DonHang dh) {
        final int w = 86;
        String eq = "+" + "=".repeat(w) + "+";
        String dash = "+" + "-".repeat(w) + "+";
        System.out.println("\n" + eq);
        System.out.println(boxLine(String.format(" DON HANG: %-10s | TRANG THAI: %-12s | NGAY DAT: %s",
                cut(dh.getMaCode(), 10), cut(dh.getTrangThai(), 12),
                dh.getNgayDat() != null ? dh.getNgayDat().format(DT_FMT) : "-"), w));
        System.out.println(boxLine(String.format(" Khach hang: %-24s | Nguoi nhan: %s",
                cut(dh.getTenKhachHang(), 24), cut(dh.getTenNguoiNhan(), 33)), w));
        System.out.println(boxLine(String.format(" SDT: %-15s | PTTT: %-12s | TT Thanh toan: %s",
                cut(dh.getSdt(), 15), cut(dh.getPhuongThucTT(), 12), cut(dh.getTrangThaiThanhToan(), 20)), w));
        System.out.println(boxLine(" Dia chi giao: " + cut(dh.getDiaChiGiao(), 70), w));
        if (dh.getTenNVXuLy() != null) {
            System.out.println(boxLine(" NV xu ly: " + cut(dh.getTenNVXuLy(), 73), w));
        }
        if (dh.getLyDoHuy() != null) {
            System.out.println(boxLine(" Ly do huy: " + cut(dh.getLyDoHuy(), 72), w));
        }
        System.out.println(dash);
        int i = 1;
        for (CtDonHang ct : dh.getChiTietList()) {
            System.out.println(boxLine(String.format(" %2d. [%-5s] %-23s | %-3s / %-10s | SL:%3d | %17s",
                    i++, cut(ct.getMaCodeSP(), 5), cut(ct.getTenSP(), 23),
                    cut(ct.getKichCo(), 3), cut(ct.getMauSac(), 10), ct.getSoLuong(), formatVnd(ct.getThanhTien())), w));
        }
        System.out.println(dash);
        System.out.println(boxLine(String.format(" TONG TIEN DON HANG: %64s", formatVnd(dh.getTongTien())), w));
        System.out.println(eq);
    }

    public static String boxLine(String inner, int width) {
        String safe = inner == null ? "" : inner;
        if (safe.length() > width) {
            safe = cut(safe, width);
        }
        return "|" + safe + " ".repeat(width - safe.length()) + "|";
    }

    public static String cut(String s, int maxLen) {
        if (s == null) {
            return "";
        }
        return s.length() <= maxLen ? s : s.substring(0, Math.max(0, maxLen - 2)) + "..";
    }
}
