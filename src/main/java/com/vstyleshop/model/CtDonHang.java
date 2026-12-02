package com.vstyleshop.model;

/** POJO ánh xạ bảng CT_DON_HANG (kèm thông tin sản phẩm, size, màu khi hiển thị). */
public class CtDonHang {
    private int maCTDH;
    private int maDH;
    private int maCTSP;
    private String maCodeSP;
    private String tenSP;
    private String kichCo;
    private String mauSac;
    private int soLuong;
    private long donGiaBan;

    public CtDonHang() {
    }

    public CtDonHang(int maCTDH, int maDH, int maCTSP, String maCodeSP, String tenSP,
                     String kichCo, String mauSac, int soLuong, long donGiaBan) {
        this.maCTDH = maCTDH;
        this.maDH = maDH;
        this.maCTSP = maCTSP;
        this.maCodeSP = maCodeSP;
        this.tenSP = tenSP;
        this.kichCo = kichCo;
        this.mauSac = mauSac;
        this.soLuong = soLuong;
        this.donGiaBan = donGiaBan;
    }

    public int getMaCTDH() { return maCTDH; }
    public void setMaCTDH(int maCTDH) { this.maCTDH = maCTDH; }

    public int getMaDH() { return maDH; }
    public void setMaDH(int maDH) { this.maDH = maDH; }

    public int getMaCTSP() { return maCTSP; }
    public void setMaCTSP(int maCTSP) { this.maCTSP = maCTSP; }

    public String getMaCodeSP() { return maCodeSP; }
    public void setMaCodeSP(String maCodeSP) { this.maCodeSP = maCodeSP; }

    public String getTenSP() { return tenSP; }
    public void setTenSP(String tenSP) { this.tenSP = tenSP; }

    public String getKichCo() { return kichCo; }
    public void setKichCo(String kichCo) { this.kichCo = kichCo; }

    public String getMauSac() { return mauSac; }
    public void setMauSac(String mauSac) { this.mauSac = mauSac; }

    public int getSoLuong() { return soLuong; }
    public void setSoLuong(int soLuong) { this.soLuong = soLuong; }

    public long getDonGiaBan() { return donGiaBan; }
    public void setDonGiaBan(long donGiaBan) { this.donGiaBan = donGiaBan; }

    /** Thuộc tính suy diễn ThanhTien = SoLuong * DonGiaBan. */
    public long getThanhTien() {
        return (long) soLuong * donGiaBan;
    }
}
