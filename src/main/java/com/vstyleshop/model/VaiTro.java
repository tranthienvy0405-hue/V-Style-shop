package com.vstyleshop.model;

/** POJO ánh xạ bảng VAI_TRO. */
public class VaiTro {
    public static final int ADMIN = 1;
    public static final int NHAN_VIEN = 2;
    public static final int KHACH_HANG = 3;

    private int maVaiTro;
    private String tenVaiTro;

    public VaiTro() {
    }

    public VaiTro(int maVaiTro, String tenVaiTro) {
        this.maVaiTro = maVaiTro;
        this.tenVaiTro = tenVaiTro;
    }

    public int getMaVaiTro() { return maVaiTro; }
    public void setMaVaiTro(int maVaiTro) { this.maVaiTro = maVaiTro; }

    public String getTenVaiTro() { return tenVaiTro; }
    public void setTenVaiTro(String tenVaiTro) { this.tenVaiTro = tenVaiTro; }
}
