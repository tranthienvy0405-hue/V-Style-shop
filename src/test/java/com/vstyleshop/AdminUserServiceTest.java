package com.vstyleshop;

import com.vstyleshop.model.NguoiDung;
import com.vstyleshop.model.VaiTro;
import com.vstyleshop.service.AdminUserService;
import com.vstyleshop.service.AuthService;
import com.vstyleshop.service.AuthorizationException;
import com.vstyleshop.service.BusinessException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Kiểm thử tích hợp xác thực tách cửa sổ (3A) và quản trị user/phân quyền (II.2). */
class AdminUserServiceTest {
    private AuthService authService;
    private AdminUserService adminUserService;

    @BeforeEach
    void setUp() throws Exception {
        TestDbSupport.resetSeedData();
        authService = new AuthService();
        adminUserService = new AdminUserService();
    }

    @Test
    void adminAndShopLoginsEnforceRoleSeparation() {
        NguoiDung admin = authService.loginForAdmin("admin", "123456");
        assertNotNull(admin);
        assertEquals(VaiTro.ADMIN, admin.getMaVaiTro());

        assertThrows(AuthorizationException.class, () -> authService.loginForAdmin("nv_quynh", "123456"));
        assertThrows(AuthorizationException.class, () -> authService.loginForAdmin("kh_an", "123456"));
        assertThrows(AuthorizationException.class, () -> authService.loginForShop("admin", "123456"));

        NguoiDung staff = authService.loginForShop("nv_quynh", "123456");
        assertEquals(VaiTro.NHAN_VIEN, staff.getMaVaiTro());
        NguoiDung customer = authService.loginForShop("kh_an", "123456");
        assertEquals(VaiTro.KHACH_HANG, customer.getMaVaiTro());
    }

    @Test
    void customerRegistrationCreatesRoleCustomerAndRejectsDuplicateUsername() {
        NguoiDung created = authService.registerCustomer("kh_moi", "123456", "Đặng Thu Hà", "0909888777", "ha@vstyle.vn", "Q.1, TP.HCM");
        assertTrue(created.getMaND() > 0);
        assertEquals(VaiTro.KHACH_HANG, created.getMaVaiTro());

        assertThrows(BusinessException.class,
                () -> authService.registerCustomer("kh_an", "123456", "Trùng Tên", "0909888778", null, null));
    }

    @Test
    void adminCanCreateEditAssignRoleAndDeleteUnusedUser() {
        NguoiDung admin = authService.loginForAdmin("admin", "123456");
        NguoiDung newStaff = adminUserService.createUser(admin, "nv_moi", "pass123", "Nguyễn Văn Quý",
                "0902000001", "quy@vstyle.vn", "Q.5", VaiTro.NHAN_VIEN);
        assertTrue(newStaff.getMaND() > 6);

        adminUserService.updateUserProfile(admin, newStaff.getMaND(), "Nguyễn Văn Quý Đã Sửa",
                "0902000099", "quy.new@vstyle.vn", "Q.10", "newpass");
        NguoiDung loggedIn = authService.loginForShop("nv_moi", "newpass");
        assertEquals("Nguyễn Văn Quý Đã Sửa", loggedIn.getHoTen());

        adminUserService.updateRoleAndStatus(admin, newStaff.getMaND(), VaiTro.ADMIN, true);
        NguoiDung promoted = authService.loginForAdmin("nv_moi", "newpass");
        assertEquals(VaiTro.ADMIN, promoted.getMaVaiTro());

        adminUserService.deleteUser(admin, newStaff.getMaND());
        List<NguoiDung> users = adminUserService.listUsers(admin);
        assertFalse(users.stream().anyMatch(u -> u.getMaND() == newStaff.getMaND()));
    }

    @Test
    void nonAdminCannotInvokeAdminOperations() {
        NguoiDung staff = authService.loginForShop("nv_quynh", "123456");
        assertThrows(AuthorizationException.class, () -> adminUserService.listUsers(staff));
        assertThrows(AuthorizationException.class,
                () -> adminUserService.updateRoleAndStatus(staff, 4, VaiTro.ADMIN, true));
        assertThrows(AuthorizationException.class, () -> adminUserService.deleteUser(staff, 4));
    }

    @Test
    void protectsSelfAndLastActiveAdminAndReferencedUsers() {
        NguoiDung admin = authService.loginForAdmin("admin", "123456");

        // Không cho tự khóa, tự hạ quyền, hoặc tự xóa chính mình
        assertThrows(BusinessException.class,
                () -> adminUserService.updateRoleAndStatus(admin, admin.getMaND(), VaiTro.ADMIN, false));
        assertThrows(BusinessException.class,
                () -> adminUserService.updateRoleAndStatus(admin, admin.getMaND(), VaiTro.NHAN_VIEN, true));
        assertThrows(BusinessException.class,
                () -> adminUserService.deleteUser(admin, admin.getMaND()));

        // Nếu có Admin thứ 2 đang hoạt động thì hạ quyền/khóa được, nhưng chặn hạ quyền/khóa Admin cuối cùng
        NguoiDung secondAdmin = adminUserService.createUser(admin, "admin2", "123456", "Admin Hai",
                "0903000001", null, null, VaiTro.ADMIN);
        adminUserService.updateRoleAndStatus(secondAdmin, admin.getMaND(), VaiTro.ADMIN, false);
        assertThrows(BusinessException.class,
                () -> adminUserService.updateRoleAndStatus(secondAdmin, secondAdmin.getMaND(), VaiTro.NHAN_VIEN, true));

        // User đã có đơn hàng (kh_an MaND=4) không thể xóa cứng mà phải khóa tài khoản
        assertThrows(BusinessException.class, () -> adminUserService.deleteUser(secondAdmin, 4));
        assertTrue(adminUserService.findUserById(secondAdmin, 4).isPresent());
        assertTrue(adminUserService.findUserById(secondAdmin, 99999).isEmpty());
        assertThrows(BusinessException.class,
                () -> adminUserService.createUser(secondAdmin, "user_long", "123456", "Ten Hop Le",
                        "0909000001", "a".repeat(105) + "@vstyle.vn", null, VaiTro.KHACH_HANG));
    }
}
