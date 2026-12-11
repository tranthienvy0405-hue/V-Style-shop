package com.vstyleshop.model;

/** DTO thống kê sản phẩm bán chạy từ các hóa đơn hợp lệ (5.3). */
public class TopSanPhamBanChay {
    private int maSP;
    private String maCode;
    private String tenSP;
    private String tenLoai;
    private int tongSoLuongBan;
    private long tongDoanhThu;

    public TopSanPhamBanChay() {
    }

    public TopSanPhamBanChay(int maSP, String maCode, String tenSP, String tenLoai,
                             int tongSoLuongBan, long tongDoanhThu) {
        this.maSP = maSP;
        this.maCode = maCode;
        this.tenSP = tenSP;
        this.tenLoai = tenLoai;
        this.tongSoLuongBan = tongSoLuongBan;
        this.tongDoanhThu = tongDoanhThu;
    }

    public int getMaSP() { return maSP; }
    public void setMaSP(int maSP) { this.maSP = maSP; }

    public String getMaCode() { return maCode; }
    public void setMaCode(String maCode) { this.maCode = maCode; }

    public String getTenSP() { return tenSP; }
    public void setTenSP(String tenSP) { this.tenSP = tenSP; }

    public String getTenLoai() { return tenLoai; }
    public void setTenLoai(String tenLoai) { this.tenLoai = tenLoai; }

    public int getTongSoLuongBan() { return tongSoLuongBan; }
    public void setTongSoLuongBan(int tongSoLuongBan) { this.tongSoLuongBan = tongSoLuongBan; }

    public long getTongDoanhThu() { return tongDoanhThu; }
    public void setTongDoanhThu(long tongDoanhThu) { this.tongDoanhThu = tongDoanhThu; }
}
