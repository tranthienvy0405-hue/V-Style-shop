package com.vstyleshop.service;

import java.sql.SQLException;

import com.vstyleshop.dao.NguoiDungDao;
import com.vstyleshop.model.NguoiDung;
import com.vstyleshop.model.VaiTro;

/** Dịch vụ xác thực tách biệt luồng AdminMain và ShopMain. */
public class AuthService {
    private final NguoiDungDao nguoiDungDao;

    public AuthService() {
        this(new NguoiDungDao());
    }

    public AuthService(NguoiDungDao nguoiDungDao) {
        this.nguoiDungDao = nguoiDungDao;
    }

    /** Đăng nhập dành riêng cho cửa sổ AdminMain (từ chối Nhân viên & Khách hàng). */
    public NguoiDung loginForAdmin(String username, String password) {
        NguoiDung user = authenticate(username, password);
        if (user.getMaVaiTro() != VaiTro.ADMIN) {
            throw new AuthorizationException("Chi tai khoan Admin moi duoc dang nhap vao giao dien Quan tri!");
        }
        return user;
    }

    /** Đăng nhập dành riêng cho cửa sổ ShopMain (Nhân viên bán hàng & Khách hàng). */
    public NguoiDung loginForShop(String username, String password) {
        NguoiDung user = authenticate(username, password);
        if (user.getMaVaiTro() == VaiTro.ADMIN) {
            throw new AuthorizationException("Tai khoan Admin vui long su dung cua so Quan tri (AdminMain)!");
        }
        return user;
    }

    /** Đăng ký tài khoản Khách hàng mới (luôn gán MaVaiTro = 3). */
    public NguoiDung registerCustomer(String username, String password, String hoTen,
                                      String sdt, String email, String diaChi) {
        validateUsername(username);
        validatePassword(password, "Mat khau");
        validateProfileFields(hoTen, sdt, email, diaChi);
        try {
            if (nguoiDungDao.findByUsername(username.trim()).isPresent()) {
                throw new BusinessException("Ten dang nhap da ton tai!");
            }
            NguoiDung khach = new NguoiDung(0, username.trim(), password, hoTen.trim(),
                    sdt.trim(), trimToNull(email), trimToNull(diaChi), VaiTro.KHACH_HANG, "Khách hàng", true);
            int id = nguoiDungDao.insert(khach);
            return nguoiDungDao.findById(id)
                    .orElseThrow(() -> new BusinessException("Khong doc lai duoc tai khoan vua dang ky."));
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi dang ky tai khoan: " + e.getMessage(), e);
        }
    }

    private NguoiDung authenticate(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new BusinessException("Ten dang nhap va mat khau khong duoc bo trong!");
        }
        try {
            NguoiDung user = nguoiDungDao.findByUsername(username.trim())
                    .orElseThrow(() -> new BusinessException("Sai ten dang nhap hoac mat khau!"));
            if (!user.getMatKhau().equals(password)) {
                throw new BusinessException("Sai ten dang nhap hoac mat khau!");
            }
            if (!user.isTrangThai()) {
                throw new BusinessException("Tai khoan da bi khoa!");
            }
            return user;
        } catch (SQLException e) {
            throw new BusinessException("Loi ket noi CSDL khi dang nhap: " + e.getMessage(), e);
        }
    }

    static void validateUsername(String username) {
        if (username == null || !username.trim().matches("[A-Za-z0-9_.-]{3,50}")) {
            throw new BusinessException("Ten dang nhap phai dai 3..50 ky tu (chu, so, _, ., -).");
        }
    }

    static void validatePassword(String password, String label) {
        if (password == null || password.contains(" ") || password.length() < 4 || password.length() > 100) {
            throw new BusinessException(label + " phai dai 4..100 ky tu va khong chua khoang trang!");
        }
    }

    static void validateProfileFields(String hoTen, String sdt, String email, String diaChi) {
        if (hoTen == null || hoTen.trim().length() < 2 || hoTen.trim().length() > 100) {
            throw new BusinessException("Ho ten phai dai 2..100 ky tu!");
        }
        if (sdt == null || !sdt.trim().matches("\\d{9,15}")) {
            throw new BusinessException("So dien thoai phai bat dau bang so 0 va co dung 10 chu so!");
        }
        if (email != null && email.trim().length() > 100) {
            throw new BusinessException("Email toi da 100 ky tu!");
        }
        if (diaChi != null && diaChi.trim().length() > 255) {
            throw new BusinessException("Dia chi toi da 255 ky tu!");
        }
    }

    static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
