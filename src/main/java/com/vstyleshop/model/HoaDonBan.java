package com.vstyleshop.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** POJO ánh xạ bảng HOA_DON_BAN (gắn 1-1 với DON_HANG đã duyệt). */
public class HoaDonBan {
    public static final String TRANG_THAI_HOP_LE = "Hợp lệ";
    public static final String TRANG_THAI_DA_HUY = "Đã hủy";

    private int maHD;
    private String maCode;
    private int maDH;
    private String maCodeDonHang;
    private int maNV;
    private String tenNhanVien;
    private String tenKhachHang;
    private String tenNguoiNhan;
    private String sdtNguoiNhan;
    private String diaChiGiao;
    private String phuongThucTT;
    private LocalDateTime ngayLap;
    private String trangThai;
    private LocalDateTime ngayHuy;
    private List<CtDonHang> chiTietList = new ArrayList<>();

    public HoaDonBan() {
    }

    public int getMaHD() { return maHD; }
    public void setMaHD(int maHD) { this.maHD = maHD; }

    public String getMaCode() { return maCode; }
    public void setMaCode(String maCode) { this.maCode = maCode; }

    public int getMaDH() { return maDH; }
    public void setMaDH(int maDH) { this.maDH = maDH; }

    public String getMaCodeDonHang() { return maCodeDonHang; }
    public void setMaCodeDonHang(String maCodeDonHang) { this.maCodeDonHang = maCodeDonHang; }

    public int getMaNV() { return maNV; }
    public void setMaNV(int maNV) { this.maNV = maNV; }

    public String getTenNhanVien() { return tenNhanVien; }
    public void setTenNhanVien(String tenNhanVien) { this.tenNhanVien = tenNhanVien; }

    public String getTenKhachHang() { return tenKhachHang; }
    public void setTenKhachHang(String tenKhachHang) { this.tenKhachHang = tenKhachHang; }

    public String getTenNguoiNhan() { return tenNguoiNhan; }
    public void setTenNguoiNhan(String tenNguoiNhan) { this.tenNguoiNhan = tenNguoiNhan; }

    public String getSdtNguoiNhan() { return sdtNguoiNhan; }
    public void setSdtNguoiNhan(String sdtNguoiNhan) { this.sdtNguoiNhan = sdtNguoiNhan; }

    public String getDiaChiGiao() { return diaChiGiao; }
    public void setDiaChiGiao(String diaChiGiao) { this.diaChiGiao = diaChiGiao; }

    public String getPhuongThucTT() { return phuongThucTT; }
    public void setPhuongThucTT(String phuongThucTT) { this.phuongThucTT = phuongThucTT; }

    public LocalDateTime getNgayLap() { return ngayLap; }
    public void setNgayLap(LocalDateTime ngayLap) { this.ngayLap = ngayLap; }

    public String getTrangThai() { return trangThai; }
    public void setTrangThai(String trangThai) { this.trangThai = trangThai; }

    public LocalDateTime getNgayHuy() { return ngayHuy; }
    public void setNgayHuy(LocalDateTime ngayHuy) { this.ngayHuy = ngayHuy; }

    public List<CtDonHang> getChiTietList() { return chiTietList; }
    public void setChiTietList(List<CtDonHang> chiTietList) {
        this.chiTietList = chiTietList != null ? chiTietList : new ArrayList<>();
    }

    public long getTongTien() {
        long sum = 0;
        for (CtDonHang ct : chiTietList) {
            sum += ct.getThanhTien();
        }
        return sum;
    }
}
