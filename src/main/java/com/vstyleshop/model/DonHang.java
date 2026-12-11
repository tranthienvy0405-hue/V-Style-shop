package com.vstyleshop.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** POJO ánh xạ bảng DON_HANG (gồm thông tin nhận hàng, thanh toán và xử lý). */
public class DonHang {
    public static final String TRANG_THAI_CHO_DUYET = "Chờ duyệt";
    public static final String TRANG_THAI_DA_DUYET = "Đã duyệt";
    public static final String TRANG_THAI_DA_HUY = "Đã hủy";

    public static final String PTTT_COD = "COD";
    public static final String PTTT_CHUYEN_KHOAN = "Chuyển khoản";

    public static final String TT_CHUA_THANH_TOAN = "Chưa thanh toán";
    public static final String TT_DA_THANH_TOAN = "Đã thanh toán";
    public static final String TT_DA_HOAN_TIEN = "Đã hoàn tiền";

    private int maDH;
    private String maCode;
    private int maKH;
    private String tenKhachHang;
    private String tenNguoiNhan;
    private String sdt;
    private String diaChiGiao;
    private String phuongThucTT;
    private String trangThaiThanhToan;
    private LocalDateTime ngayThanhToan;
    private String ghiChu;
    private String trangThai;
    private LocalDateTime ngayDat;
    private Integer maNVXuLy;
    private String tenNVXuLy;
    private LocalDateTime ngayDuyet;
    private LocalDateTime ngayHuy;
    private String lyDoHuy;
    private List<CtDonHang> chiTietList = new ArrayList<>();
    private String maVoucher;
    private long soTienGiam;

    public DonHang() {
    }

    public int getMaDH() { return maDH; }
    public void setMaDH(int maDH) { this.maDH = maDH; }

    public String getMaCode() { return maCode; }
    public void setMaCode(String maCode) { this.maCode = maCode; }

    public int getMaKH() { return maKH; }
    public void setMaKH(int maKH) { this.maKH = maKH; }

    public String getTenKhachHang() { return tenKhachHang; }
    public void setTenKhachHang(String tenKhachHang) { this.tenKhachHang = tenKhachHang; }

    public String getTenNguoiNhan() { return tenNguoiNhan; }
    public void setTenNguoiNhan(String tenNguoiNhan) { this.tenNguoiNhan = tenNguoiNhan; }

    public String getSdt() { return sdt; }
    public void setSdt(String sdt) { this.sdt = sdt; }

    public String getDiaChiGiao() { return diaChiGiao; }
    public void setDiaChiGiao(String diaChiGiao) { this.diaChiGiao = diaChiGiao; }

    public String getPhuongThucTT() { return phuongThucTT; }
    public void setPhuongThucTT(String phuongThucTT) { this.phuongThucTT = phuongThucTT; }

    public String getTrangThaiThanhToan() { return trangThaiThanhToan; }
    public void setTrangThaiThanhToan(String trangThaiThanhToan) { this.trangThaiThanhToan = trangThaiThanhToan; }

    public LocalDateTime getNgayThanhToan() { return ngayThanhToan; }
    public void setNgayThanhToan(LocalDateTime ngayThanhToan) { this.ngayThanhToan = ngayThanhToan; }

    public String getGhiChu() { return ghiChu; }
    public void setGhiChu(String ghiChu) { this.ghiChu = ghiChu; }

    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String trangThai) { this.trangThai = trangThai; }

    public LocalDateTime getNgayDat() { return ngayDat; }
    public void setNgayDat(LocalDateTime ngayDat) { this.ngayDat = ngayDat; }

    public Integer getMaNVXuLy() { return maNVXuLy; }
    public void setMaNVXuLy(Integer maNVXuLy) { this.maNVXuLy = maNVXuLy; }

    public String getTenNVXuLy() { return tenNVXuLy; }
    public void setTenNVXuLy(String tenNVXuLy) { this.tenNVXuLy = tenNVXuLy; }

    public LocalDateTime getNgayDuyet() { return ngayDuyet; }
    public void setNgayDuyet(LocalDateTime ngayDuyet) { this.ngayDuyet = ngayDuyet; }

    public LocalDateTime getNgayHuy() { return ngayHuy; }
    public void setNgayHuy(LocalDateTime ngayHuy) { this.ngayHuy = ngayHuy; }

    public String getLyDoHuy() { return lyDoHuy; }
    public void setLyDoHuy(String lyDoHuy) { this.lyDoHuy = lyDoHuy; }

    public List<CtDonHang> getChiTietList() { return chiTietList; }
    public void setChiTietList(List<CtDonHang> chiTietList) {
        this.chiTietList = chiTietList != null ? chiTietList : new ArrayList<>();
    }
    public String getMaVoucher() { return maVoucher; }
    public void setMaVoucher(String maVoucher) { this.maVoucher = maVoucher; }

    public long getSoTienGiam() { return soTienGiam; }
    public void setSoTienGiam(long soTienGiam) { this.soTienGiam = soTienGiam; }

    public long getTongTien() {
        return Math.max(0, getTamTinh() - soTienGiam);
    }

    public long getTamTinh() {
        long sum = 0;
        for (CtDonHang ct : chiTietList) {
         sum += ct.getThanhTien();
        }
        return sum;
    }
}
