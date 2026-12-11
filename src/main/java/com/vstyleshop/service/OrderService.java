package com.vstyleshop.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.vstyleshop.config.DatabaseConnection;
import com.vstyleshop.dao.DonHangDao;
import com.vstyleshop.dao.HoaDonDao;
import com.vstyleshop.dao.SanPhamDao;
import com.vstyleshop.dao.VoucherDao;
import com.vstyleshop.model.ChiTietSanPham;
import com.vstyleshop.model.CtDonHang;
import com.vstyleshop.model.DonHang;
import com.vstyleshop.model.HoaDonBan;
import com.vstyleshop.model.NguoiDung;
import com.vstyleshop.model.VaiTro;
import com.vstyleshop.model.Voucher;

/** Dịch vụ xử lý đặt hàng, duyệt/hủy đơn nguyên tử (JDBC Transaction) và xuất hóa đơn bán. */
public class OrderService {
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final DonHangDao donHangDao;
    private final HoaDonDao hoaDonDao;
    private final SanPhamDao sanPhamDao;
    private final VoucherDao voucherDao;

    public OrderService() {
        this(new DonHangDao(), new HoaDonDao(), new SanPhamDao(), new VoucherDao());
    }

    public OrderService(DonHangDao donHangDao, HoaDonDao hoaDonDao, SanPhamDao sanPhamDao, VoucherDao voucherDao) {
        this.donHangDao = donHangDao;
        this.hoaDonDao = hoaDonDao;
        this.sanPhamDao = sanPhamDao;
        this.voucherDao = voucherDao;
    }

    /** Lấy danh sách voucher đang còn hiệu lực để hiển thị gợi ý cho khách. */
    public List<Voucher> getAvailableVouchers() {
        try {
            return voucherDao.findAvailableVouchers();
        } catch (SQLException e) {
            throw new BusinessException("Loi khi tai danh sach voucher: " + e.getMessage(), e);
        }
    }

    /** Kiểm tra tính hợp lệ của mã Voucher trước khi đặt hàng. */
    public Voucher checkVoucher(String maVoucher, long tamTinh) {
        if (maVoucher == null || maVoucher.isBlank()) {
            return null;
        }
        try {
            Voucher v = voucherDao.findByCode(maVoucher)
                    .orElseThrow(() -> new BusinessException("Ma voucher '" + maVoucher.trim() + "' khong ton tai!"));
            if (!v.isTrangThai()) {
                throw new BusinessException("Ma voucher nay da bi vo hieu hoa.");
            }
            if (v.getSoLuong() <= 0) {
                throw new BusinessException("Ma voucher nay da het luot su dung.");
            }
            if (v.getNgayHetHan() != null && v.getNgayHetHan().isBefore(LocalDateTime.now())) {
                throw new BusinessException("Ma voucher nay da het han su dung.");
            }
            if (tamTinh < v.getDonToiThieu()) {
                throw new BusinessException(String.format("Don hang phai dat toi thieu %,d VND de ap dung ma nay!", v.getDonToiThieu()));
            }
            return v;
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi kiem tra voucher: " + e.getMessage(), e);
        }
    }

    /** Giữ lại hàm placeOrder 7 tham số cũ để không ảnh hưởng các file gọi cũ. */
    public DonHang placeOrder(NguoiDung customer, String tenNguoiNhan, String sdt, String diaChiGiao,
                              String phuongThucTT, String ghiChu, Map<Integer, Integer> variantQtyMap) {
        return placeOrder(customer, tenNguoiNhan, sdt, diaChiGiao, phuongThucTT, ghiChu, null, variantQtyMap);
    }

    /** Khách hàng đặt mua giỏ hàng có hỗ trợ áp dụng Voucher nguyên tử trong Transaction. */
    public DonHang placeOrder(NguoiDung customer, String tenNguoiNhan, String sdt, String diaChiGiao,
                              String phuongThucTT, String ghiChu, String maVoucher, Map<Integer, Integer> variantQtyMap) {
        if (customer == null || customer.getMaVaiTro() != VaiTro.KHACH_HANG || !customer.isTrangThai()) {
            throw new AuthorizationException("Chi tai khoan Khach hang hop le moi duoc dat hang!");
        }
        validateOrderInputs(tenNguoiNhan, sdt, diaChiGiao, phuongThucTT, ghiChu, variantQtyMap);

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                List<CtDonHang> items = new ArrayList<>();
                long tamTinh = 0;
                for (Map.Entry<Integer, Integer> entry : variantQtyMap.entrySet()) {
                    int maCTSP = entry.getKey();
                    int qty = entry.getValue() == null ? 0 : entry.getValue();
                    if (qty <= 0) {
                        throw new BusinessException("So luong mua phai > 0!");
                    }
                    ChiTietSanPham ctsp = sanPhamDao.findVariantJoinedForOrder(conn, maCTSP)
                            .orElseThrow(() -> new BusinessException("Khong tim thay bien the san pham MaCTSP = " + maCTSP));
                    if (!ctsp.isSanPhamDangBan()) {
                        throw new BusinessException("San pham '" + ctsp.getTenSP() + "' da ngung kinh doanh.");
                    }
                   if (ctsp.getSoLuongKhaDung() < qty) {
                        throw new BusinessException("San pham '" + ctsp.getTenSP() + "' ("
                                + ctsp.getKichCo() + "/" + ctsp.getMauSac() + ") chi con " + ctsp.getSoLuongKhaDung() + " kha dung");
                    }
                    String label = ctsp.getTenSP() + " (" + ctsp.getKichCo() + "/" + ctsp.getMauSac() + ")";
                    sanPhamDao.reserveStockInTx(conn, maCTSP, qty, label);
                    CtDonHang item = new CtDonHang(0, 0, maCTSP, ctsp.getMaCodeSP(), ctsp.getTenSP(),
                            ctsp.getKichCo(), ctsp.getMauSac(), qty, ctsp.getGiaBan());
                    items.add(item);
                    tamTinh += item.getThanhTien();
                }

                // Khóa dòng voucher, kiểm tra lại lần cuối và trừ 1 lượt dùng trong Transaction
                String appliedCode = null;
                long soTienGiam = 0;
                if (maVoucher != null && !maVoucher.isBlank()) {
                    Voucher v = voucherDao.findByCodeForUpdate(conn, maVoucher)
                            .orElseThrow(() -> new BusinessException("Ma voucher khong ton tai!"));
                    if (!v.isTrangThai() || v.getSoLuong() <= 0 ||
                            (v.getNgayHetHan() != null && v.getNgayHetHan().isBefore(LocalDateTime.now()))) {
                        throw new BusinessException("Voucher khong hop le hoac da het luot!");
                    }
                    if (tamTinh < v.getDonToiThieu()) {
                        throw new BusinessException("Don hang chua dat gia tri toi thieu de dung voucher!");
                    }
                    soTienGiam = v.tinhSoTienGiam(tamTinh);
                    appliedCode = v.getMaVoucher();
                    voucherDao.decrementQuantityInTx(conn, appliedCode);
                }

                DonHang dh = new DonHang();
                dh.setMaKH(customer.getMaND());
                dh.setTenKhachHang(customer.getHoTen());
                dh.setTenNguoiNhan(tenNguoiNhan.trim());
                dh.setSdt(sdt.trim());
                dh.setDiaChiGiao(diaChiGiao.trim());
                dh.setPhuongThucTT(phuongThucTT.trim());
                dh.setTrangThaiThanhToan(DonHang.TT_CHUA_THANH_TOAN);
                dh.setGhiChu(ghiChu);
                dh.setTrangThai(DonHang.TRANG_THAI_CHO_DUYET);
                dh.setNgayDat(LocalDateTime.now());
                dh.setMaVoucher(appliedCode);
                dh.setSoTienGiam(soTienGiam);
                dh.setChiTietList(items);

                donHangDao.insertOrderInTx(conn, dh);
                conn.commit();
                return donHangDao.findByIdOrCode(conn, dh.getMaCode()).orElse(dh);
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi dat hang: " + e.getMessage(), e);
        }
    }

    public List<DonHang> getOrdersByCustomer(NguoiDung customer) {
        if (customer == null || customer.getMaVaiTro() != VaiTro.KHACH_HANG || !customer.isTrangThai()) {
            throw new AuthorizationException("Chi Khach hang moi xem duoc lich su mua hang ca nhan!");
        }
        try {
            return donHangDao.findByCustomer(customer.getMaND());
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi tai lich su don hang: " + e.getMessage(), e);
        }
    }

    public List<DonHang> getAllOrders(NguoiDung staff) {
        ProductService.requireStaff(staff);
        try {
            return donHangDao.findAll();
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi tai danh sach don hang: " + e.getMessage(), e);
        }
    }

    public DonHang getOrderDetail(String idOrCode) {
        try {
            return donHangDao.findByIdOrCode(idOrCode)
                    .orElseThrow(() -> new BusinessException("Khong tim thay don hang: " + idOrCode));
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi xem chi tiet don hang: " + e.getMessage(), e);
        }
    }

    /** Khách tự hủy đơn khi đơn đang ở trạng thái Chờ duyệt. */
    public void cancelOwnPendingOrder(NguoiDung customer, String orderCodeOrId, String lyDoHuy) {
        if (customer == null || customer.getMaVaiTro() != VaiTro.KHACH_HANG || !customer.isTrangThai()) {
            throw new AuthorizationException("Chi Khach hang hop le moi duoc huy don nay!");
        }
        String cleanReason = validateCancelReason(lyDoHuy);
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                DonHang dh = donHangDao.findByIdOrCodeForUpdate(conn, orderCodeOrId)
                        .orElseThrow(() -> new BusinessException("Khong tim thay don hang: " + orderCodeOrId));
                if (dh.getMaKH() != customer.getMaND()) {
                    throw new AuthorizationException("Ban khong co quyen huy don hang cua khach khac!");
                }
                if (!DonHang.TRANG_THAI_CHO_DUYET.equals(dh.getTrangThai())) {
                    throw new BusinessException("Chi co the huy don khi don dang o trang thai 'Chờ duyệt'!");
                }
                for (CtDonHang ct : dh.getChiTietList()) {
                    sanPhamDao.releaseReservedStockInTx(conn, ct.getMaCTSP(), ct.getSoLuong());
                }
                donHangDao.updateOrderStatusInTx(conn, dh.getMaDH(), DonHang.TRANG_THAI_DA_HUY, null,
                        null, LocalDateTime.now(), cleanReason, dh.getTrangThaiThanhToan());
                conn.commit();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi huy don: " + e.getMessage(), e);
        }
    }

    /** Nhân viên duyệt đơn nguyên tử (4.1 + 4.3): trừ tồn tất cả dòng -> Đã duyệt -> lập HOA_DON_BAN. */
    public HoaDonBan approveOrder(NguoiDung staff, String orderCodeOrId) {
        ProductService.requireStaff(staff);
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                DonHang dh = donHangDao.findByIdOrCodeForUpdate(conn, orderCodeOrId)
                        .orElseThrow(() -> new BusinessException("Khong tim thay don hang: " + orderCodeOrId));
                if (DonHang.TRANG_THAI_DA_DUYET.equals(dh.getTrangThai())) {
                    throw new BusinessException("Don hang '" + dh.getMaCode() + "' da duoc duyet truoc do!");
                }
                if (DonHang.TRANG_THAI_DA_HUY.equals(dh.getTrangThai())) {
                    throw new BusinessException("Don hang '" + dh.getMaCode() + "' da bi huy, khong the duyet!");
                }
                if (dh.getChiTietList().isEmpty()) {
                    throw new BusinessException("Don hang khong co chi tiet san pham!");
                }

                for (CtDonHang ct : dh.getChiTietList()) {
                    String label = ct.getTenSP() + " (" + ct.getKichCo() + "/" + ct.getMauSac() + ")";
                    sanPhamDao.commitReservedStockInTx(conn, ct.getMaCTSP(), ct.getSoLuong(), label);
                }

                LocalDateTime now = LocalDateTime.now();
                donHangDao.updateOrderStatusInTx(conn, dh.getMaDH(), DonHang.TRANG_THAI_DA_DUYET,
                        staff.getMaND(), now, null, null, dh.getTrangThaiThanhToan());
                HoaDonBan hd = hoaDonDao.insertInvoiceInTx(conn, dh.getMaDH(), staff.getMaND(), now);
                conn.commit();
                return hd;
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi duyet don hang: " + e.getMessage(), e);
        }
    }

    /** Nhân viên hủy đơn nguyên tử (4.2): nếu Đã duyệt thì hoàn kho + hủy hóa đơn + cập nhật hoàn tiền. */
    public DonHang cancelOrderByStaff(NguoiDung staff, String orderCodeOrId, String lyDoHuy) {
        ProductService.requireStaff(staff);
        String cleanReason = validateCancelReason(lyDoHuy);
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                DonHang dh = donHangDao.findByIdOrCodeForUpdate(conn, orderCodeOrId)
                        .orElseThrow(() -> new BusinessException("Khong tim thay don hang: " + orderCodeOrId));
                if (DonHang.TRANG_THAI_DA_HUY.equals(dh.getTrangThai())) {
                    throw new BusinessException("Don hang '" + dh.getMaCode() + "' da bi huy truoc do!");
                }

                LocalDateTime now = LocalDateTime.now();
                if (DonHang.TRANG_THAI_CHO_DUYET.equals(dh.getTrangThai())) {
                    for (CtDonHang ct : dh.getChiTietList()) {
                        sanPhamDao.releaseReservedStockInTx(conn, ct.getMaCTSP(), ct.getSoLuong());
                    }
                } else if (DonHang.TRANG_THAI_DA_DUYET.equals(dh.getTrangThai())) {
                    for (CtDonHang ct : dh.getChiTietList()) {
                        String label = ct.getTenSP() + " (" + ct.getKichCo() + "/" + ct.getMauSac() + ")";
                        sanPhamDao.adjustStockInTx(conn, ct.getMaCTSP(), ct.getSoLuong(), label);
                    }
                    hoaDonDao.cancelInvoiceByOrderIdInTx(conn, dh.getMaDH(), now);
                }

                String nextPaymentStatus = DonHang.TT_DA_THANH_TOAN.equals(dh.getTrangThaiThanhToan())
                        ? DonHang.TT_DA_HOAN_TIEN
                        : dh.getTrangThaiThanhToan();

                donHangDao.updateOrderStatusInTx(conn, dh.getMaDH(), DonHang.TRANG_THAI_DA_HUY,
                        staff.getMaND(), null, now, cleanReason, nextPaymentStatus);
                conn.commit();
                return donHangDao.findByIdOrCode(conn, dh.getMaCode()).orElseThrow();
            } catch (RuntimeException | SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi huy don hang: " + e.getMessage(), e);
        }
    }

    public List<HoaDonBan> getInvoicesByDateRange(NguoiDung staff, LocalDate fromDate, LocalDate toDate) {
        ProductService.requireStaff(staff);
        if (fromDate == null || toDate == null || toDate.isBefore(fromDate)) {
            throw new BusinessException("Khoang ngay khong hop le!");
        }
        try {
            return hoaDonDao.findByDateRange(fromDate, toDate);
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi tra cuu hoa don: " + e.getMessage(), e);
        }
    }

    public HoaDonBan getInvoiceDetail(NguoiDung staff, String invoiceOrOrderCode) {
        ProductService.requireStaff(staff);
        try {
            return hoaDonDao.findByCodeOrOrderCode(invoiceOrOrderCode)
                    .orElseThrow(() -> new BusinessException(
                            "Khong tim thay hoa don (don hang chua duoc duyet hoac sai ma): " + invoiceOrOrderCode));
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi xem hoa don: " + e.getMessage(), e);
        }
    }

    public String formatInvoiceText(HoaDonBan hd) {
        StringBuilder sb = new StringBuilder();
        String sepEq = "+" + "=".repeat(86) + "+\n";
        String sepDash = "+" + "-".repeat(86) + "+\n";
        sb.append(sepEq);
        sb.append(boxRow("                            HOA DON BAN HANG - V-STYLE SHOP"));
        sb.append(sepEq);
        sb.append(boxRow(String.format("  Ma hoa don  : %-22s |  Ma don hang : %s",
                hd.getMaCode(), hd.getMaCodeDonHang())));
        sb.append(boxRow(String.format("  Ngay lap    : %-22s |  Trang thai  : %s",
                hd.getNgayLap() != null ? hd.getNgayLap().format(DT_FMT) : "-", hd.getTrangThai())));
        sb.append(boxRow(String.format("  Nhan vien   : %-22s |  PTTT        : %s",
                truncate(hd.getTenNhanVien(), 22), hd.getPhuongThucTT())));
        sb.append(boxRow(String.format("  Khach hang  : %-22s |  SDT nhan    : %s",
                truncate(hd.getTenKhachHang(), 22), hd.getSdtNguoiNhan())));
        sb.append(boxRow("  Nguoi nhan  : " + hd.getTenNguoiNhan()));
        sb.append(boxRow("  Dia chi     : " + hd.getDiaChiGiao()));
        sb.append(sepDash);
        sb.append(boxRow("  STT | Ma SP  | Ten san pham               | Size/Mau         |  SL |    Thanh tien"));
        sb.append(sepDash);
        int i = 1;
        for (CtDonHang ct : hd.getChiTietList()) {
            String bienThe = ct.getKichCo() + " - " + ct.getMauSac();
            sb.append(boxRow(String.format(Locale.US,
                    "  %-3d | %-6s | %-26s | %-16s | %3d | %,10d VND",
                    i++, ct.getMaCodeSP(), truncate(ct.getTenSP(), 26), truncate(bienThe, 16),
                    ct.getSoLuong(), ct.getThanhTien())));
        }
        sb.append(sepDash);
        sb.append(boxRow(String.format(Locale.US, "  TONG CONG THANH TOAN : %,56d VND", hd.getTongTien())));
        if (hd.getNgayHuy() != null) {
            sb.append(boxRow("  Ngay huy hoa don     : " + hd.getNgayHuy().format(DT_FMT)));
        }
        sb.append(sepEq);
        return sb.toString();
    }

    private static String boxRow(String content) {
        String safe = content == null ? "" : content;
        if (safe.length() > 86) {
            safe = safe.substring(0, 84) + "..";
        }
        return "|" + safe + " ".repeat(86 - safe.length()) + "|\n";
    }

    /** Lưu hóa đơn ra file UTF-8; từ chối nếu đơn chưa có hóa đơn trong HOA_DON_BAN. */
    public Path exportInvoiceToTxt(NguoiDung staff, String invoiceOrOrderCode, Path outputDir) {
        HoaDonBan hd = getInvoiceDetail(staff, invoiceOrOrderCode);
        String content = formatInvoiceText(hd);
        try {
            Files.createDirectories(outputDir);
            Path target = outputDir.resolve("HoaDon_" + hd.getMaCode() + ".txt");
            Files.writeString(target, content, StandardCharsets.UTF_8);
            return target;
        } catch (IOException e) {
            throw new BusinessException("Loi khi luu file hoa don: " + e.getMessage(), e);
        }
    }

    private static void validateOrderInputs(String tenNguoiNhan, String sdt, String diaChiGiao,
                                            String phuongThucTT, String ghiChu, Map<Integer, Integer> variantQtyMap) {
        if (tenNguoiNhan == null || tenNguoiNhan.trim().length() < 2 || tenNguoiNhan.trim().length() > 100
                || !tenNguoiNhan.trim().matches("[\\p{L} ]+")) {
            throw new BusinessException("Ten nguoi nhan phai dai 2..100 ky tu va chi gom chu cai.");
        }
        if (sdt == null || !sdt.trim().matches("0\\d{9}")) {
            throw new BusinessException("So dien thoai nhan hang phai bat dau bang so 0 va co dung 10 chu so.");
        }
        if (diaChiGiao == null || diaChiGiao.trim().length() < 5 || diaChiGiao.trim().length() > 255
                || !diaChiGiao.trim().matches(".*[\\p{L}].*")) {
            throw new BusinessException("Dia chi giao hang phai dai 5..255 ky tu va co dia danh hop le.");
        }
        if (ghiChu != null && ghiChu.trim().length() > 255) {
            throw new BusinessException("Ghi chu don hang toi da 255 ky tu.");
        }
        if (!DonHang.PTTT_COD.equals(phuongThucTT) && !DonHang.PTTT_CHUYEN_KHOAN.equals(phuongThucTT)) {
            throw new BusinessException("Phuong thuc thanh toan chi chap nhan 'COD' hoac 'Chuyển khoản'.");
        }
        if (variantQtyMap == null || variantQtyMap.isEmpty()) {
            throw new BusinessException("Gio hang khong duoc de trong!");
        }
    }

    private static String validateCancelReason(String lyDoHuy) {
        if (lyDoHuy == null || lyDoHuy.isBlank()) {
            throw new BusinessException("Vui long nhap ly do huy don.");
        }
        String trimmed = lyDoHuy.trim();
        if (trimmed.length() > 255) {
            throw new BusinessException("Ly do huy don toi da 255 ky tu.");
        }
        return trimmed;
    }

    private static String truncate(String s, int maxLen) {
        if (s == null) {
            return "";
        }
        return s.length() <= maxLen ? s : s.substring(0, maxLen - 2) + "..";
    }
    public List<DonHang> getDonHangChoDuyet() {
        return donHangDao.findByTrangThai("Chờ duyệt");
    }   
}
