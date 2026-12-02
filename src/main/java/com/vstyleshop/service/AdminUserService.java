package com.vstyleshop.service;

import com.vstyleshop.dao.NguoiDungDao;
import com.vstyleshop.model.NguoiDung;
import com.vstyleshop.model.VaiTro;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Dịch vụ quản trị người dùng & phân quyền (II.2 — kiểm tra quyền Admin trên mọi thao tác). */
public class AdminUserService {
    private final NguoiDungDao nguoiDungDao;

    public AdminUserService() {
        this(new NguoiDungDao());
    }

    public AdminUserService(NguoiDungDao nguoiDungDao) {
        this.nguoiDungDao = nguoiDungDao;
    }

    public List<VaiTro> listRoles(NguoiDung actor) {
        requireAdmin(actor);
        try {
            return nguoiDungDao.findAllRoles();
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi tai danh sach vai tro: " + e.getMessage(), e);
        }
    }

    public List<NguoiDung> listUsers(NguoiDung actor) {
        requireAdmin(actor);
        try {
            return nguoiDungDao.findAll();
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi tai danh sach nguoi dung: " + e.getMessage(), e);
        }
    }

    public Optional<NguoiDung> findUserById(NguoiDung actor, int targetMaND) {
        requireAdmin(actor);
        try {
            return nguoiDungDao.findById(targetMaND);
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi tim nguoi dung: " + e.getMessage(), e);
        }
    }

    public NguoiDung createUser(NguoiDung actor, String tenDangNhap, String matKhau, String hoTen,
                                String sdt, String email, String diaChi, int maVaiTro) {
        requireAdmin(actor);
        if (maVaiTro < VaiTro.ADMIN || maVaiTro > VaiTro.KHACH_HANG) {
            throw new BusinessException("Ma vai tro khong hop le (chi nhan 1..3)!");
        }
        AuthService.validateUsername(tenDangNhap);
        AuthService.validatePassword(matKhau, "Mat khau");
        AuthService.validateProfileFields(hoTen, sdt, email, diaChi);

        try {
            if (nguoiDungDao.findByUsername(tenDangNhap.trim()).isPresent()) {
                throw new BusinessException("Ten dang nhap '" + tenDangNhap.trim() + "' da ton tai!");
            }
            NguoiDung user = new NguoiDung(0, tenDangNhap.trim(), matKhau, hoTen.trim(),
                    sdt.trim(), AuthService.trimToNull(email), AuthService.trimToNull(diaChi), maVaiTro, null, true);
            int id = nguoiDungDao.insert(user);
            return nguoiDungDao.findById(id)
                    .orElseThrow(() -> new BusinessException("Khong doc lai duoc user vua tao."));
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi tao nguoi dung: " + e.getMessage(), e);
        }
    }

    public void updateUserProfile(NguoiDung actor, int targetMaND, String hoTen, String sdt,
                                  String email, String diaChi, String newPasswordOrNull) {
        requireAdmin(actor);
        AuthService.validateProfileFields(hoTen, sdt, email, diaChi);
        if (newPasswordOrNull != null && !newPasswordOrNull.isBlank()) {
            AuthService.validatePassword(newPasswordOrNull, "Mat khau moi");
        }

        try {
            if (!nguoiDungDao.updateProfile(targetMaND, hoTen.trim(), sdt.trim(),
                    AuthService.trimToNull(email), AuthService.trimToNull(diaChi), newPasswordOrNull)) {
                throw new BusinessException("Khong tim thay nguoi dung co MaND = " + targetMaND);
            }
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi cap nhat nguoi dung: " + e.getMessage(), e);
        }
    }

    public void updateRoleAndStatus(NguoiDung actor, int targetMaND, int newRole, boolean newStatus) {
        requireAdmin(actor);
        if (newRole < VaiTro.ADMIN || newRole > VaiTro.KHACH_HANG) {
            throw new BusinessException("Ma vai tro khong hop le (chi nhan 1..3)!");
        }
        if (actor.getMaND() == targetMaND) {
            if (!newStatus) {
                throw new BusinessException("Khong duoc phep tu khoa tai khoan dang dang nhap!");
            }
            if (newRole != VaiTro.ADMIN) {
                throw new BusinessException("Khong duoc phep tu ha quyen Admin cua chinh minh!");
            }
        }
        try {
            nguoiDungDao.updateRoleAndStatusSafely(targetMaND, newRole, newStatus);
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi cap nhat quyen/trang thai: " + e.getMessage(), e);
        }
    }

    public void deleteUser(NguoiDung actor, int targetMaND) {
        requireAdmin(actor);
        if (actor.getMaND() == targetMaND) {
            throw new BusinessException("Khong duoc phep tu xoa tai khoan Admin dang dang nhap!");
        }
        try {
            nguoiDungDao.deleteUserSafely(targetMaND);
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi xoa nguoi dung: " + e.getMessage(), e);
        }
    }

    private static void requireAdmin(NguoiDung actor) {
        if (actor == null || actor.getMaVaiTro() != VaiTro.ADMIN || !actor.isTrangThai()) {
            throw new AuthorizationException("Ban khong co quyen Quan tri vien (Admin)!");
        }
    }
}
