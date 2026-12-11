package com.vstyleshop.model;

import java.util.List;

/** POJO ánh xạ bảng CHI_TIET_SAN_PHAM (biến thể KichCo + MauSac + SoLuongTon). */
public class ChiTietSanPham {
    public static final List<String> VALID_SIZES = List.of("S", "M", "L", "XL", "XXL");

    private int maCTSP;
    private int maSP;
    private String kichCo;
    private String mauSac;
    private int soLuongTon;
    private int soLuongDatTruoc;

    private String maCodeSP;
    private String tenSP;
    private String tenLoai;
    private long giaBan;
    private boolean sanPhamDangBan;

    public ChiTietSanPham() {
    }

    public ChiTietSanPham(int maCTSP, int maSP, String kichCo, String mauSac, int soLuongTon) {
        this.maCTSP = maCTSP;
        this.maSP = maSP;
        this.kichCo = kichCo;
        this.mauSac = mauSac;
        this.soLuongTon = soLuongTon;
    }

    public int getMaCTSP() { return maCTSP; }
    public void setMaCTSP(int maCTSP) { this.maCTSP = maCTSP; }

    public int getMaSP() { return maSP; }
    public void setMaSP(int maSP) { this.maSP = maSP; }

    public String getKichCo() { return kichCo; }
    public void setKichCo(String kichCo) { this.kichCo = kichCo; }

    public String getMauSac() { return mauSac; }
    public void setMauSac(String mauSac) { this.mauSac = mauSac; }

    public int getSoLuongTon() { return soLuongTon; }
    public void setSoLuongTon(int soLuongTon) { this.soLuongTon = soLuongTon; }

    public String getMaCodeSP() { return maCodeSP; }
    public void setMaCodeSP(String maCodeSP) { this.maCodeSP = maCodeSP; }

    public String getTenSP() { return tenSP; }
    public void setTenSP(String tenSP) { this.tenSP = tenSP; }

    public String getTenLoai() { return tenLoai; }
    public void setTenLoai(String tenLoai) { this.tenLoai = tenLoai; }

    public long getGiaBan() { return giaBan; }
    public void setGiaBan(long giaBan) { this.giaBan = giaBan; }

    public boolean isSanPhamDangBan() { return sanPhamDangBan; }
    public void setSanPhamDangBan(boolean sanPhamDangBan) { this.sanPhamDangBan = sanPhamDangBan; }

    public int getSoLuongDatTruoc() { return soLuongDatTruoc; }
    public void setSoLuongDatTruoc(int soLuongDatTruoc) { this.soLuongDatTruoc = soLuongDatTruoc; }

    /** Số lượng thực tế khách có thể đặt mua = Tồn thực tế - Đang giữ chỗ */
    public int getSoLuongKhaDung() {
        return Math.max(0, soLuongTon - soLuongDatTruoc);
    }
}
