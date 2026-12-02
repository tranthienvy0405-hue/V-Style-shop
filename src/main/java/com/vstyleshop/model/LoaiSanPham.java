package com.vstyleshop.model;

/** POJO ánh xạ bảng LOAI_SAN_PHAM. */
public class LoaiSanPham {
    private int maLoai;
    private String tenLoai;

    public LoaiSanPham() {
    }

    public LoaiSanPham(int maLoai, String tenLoai) {
        this.maLoai = maLoai;
        this.tenLoai = tenLoai;
    }

    public int getMaLoai() { return maLoai; }
    public void setMaLoai(int maLoai) { this.maLoai = maLoai; }

    public String getTenLoai() { return tenLoai; }
    public void setTenLoai(String tenLoai) { this.tenLoai = tenLoai; }
}
