package com.vstyleshop.model;

import java.util.ArrayList;
import java.util.List;

/** POJO ánh xạ bảng SAN_PHAM (kèm TenLoai và danh sách biến thể). */
public class SanPham {
    private int maSP;
    private String maCode;
    private String tenSP;
    private int maLoai;
    private String tenLoai;
    private long giaBan;
    private String moTa;
    private boolean trangThai;
    private List<ChiTietSanPham> chiTietList = new ArrayList<>();

    public SanPham() {
    }

    public SanPham(int maSP, String maCode, String tenSP, int maLoai, String tenLoai,
                   long giaBan, String moTa, boolean trangThai) {
        this.maSP = maSP;
        this.maCode = maCode;
        this.tenSP = tenSP;
        this.maLoai = maLoai;
        this.tenLoai = tenLoai;
        this.giaBan = giaBan;
        this.moTa = moTa;
        this.trangThai = trangThai;
    }

    public int getMaSP() { return maSP; }
    public void setMaSP(int maSP) { this.maSP = maSP; }

    public String getMaCode() { return maCode; }
    public void setMaCode(String maCode) { this.maCode = maCode; }

    public String getTenSP() { return tenSP; }
    public void setTenSP(String tenSP) { this.tenSP = tenSP; }

    public int getMaLoai() { return maLoai; }
    public void setMaLoai(int maLoai) { this.maLoai = maLoai; }

    public String getTenLoai() { return tenLoai; }
    public void setTenLoai(String tenLoai) { this.tenLoai = tenLoai; }

    public long getGiaBan() { return giaBan; }
    public void setGiaBan(long giaBan) { this.giaBan = giaBan; }

    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa; }

    public boolean isTrangThai() { return trangThai; }
    public void setTrangThai(boolean trangThai) { this.trangThai = trangThai; }

    public List<ChiTietSanPham> getChiTietList() { return chiTietList; }
    public void setChiTietList(List<ChiTietSanPham> chiTietList) {
        this.chiTietList = chiTietList != null ? chiTietList : new ArrayList<>();
    }
}
