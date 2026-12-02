package com.vstyleshop.model;

/** POJO ánh xạ bảng NGUOI_DUNG (kèm TenVaiTro khi JOIN VAI_TRO). */
public class NguoiDung {
    private int maND;
    private String tenDangNhap;
    private String matKhau;
    private String hoTen;
    private String sdt;
    private String email;
    private String diaChi;
    private int maVaiTro;
    private String tenVaiTro;
    private boolean trangThai;

    public NguoiDung() {
    }

    public NguoiDung(int maND, String tenDangNhap, String matKhau, String hoTen, String sdt,
                     String email, String diaChi, int maVaiTro, String tenVaiTro, boolean trangThai) {
        this.maND = maND;
        this.tenDangNhap = tenDangNhap;
        this.matKhau = matKhau;
        this.hoTen = hoTen;
        this.sdt = sdt;
        this.email = email;
        this.diaChi = diaChi;
        this.maVaiTro = maVaiTro;
        this.tenVaiTro = tenVaiTro;
        this.trangThai = trangThai;
    }

    public int getMaND() { return maND; }
    public void setMaND(int maND) { this.maND = maND; }

    public String getTenDangNhap() { return tenDangNhap; }
    public void setTenDangNhap(String tenDangNhap) { this.tenDangNhap = tenDangNhap; }

    public String getMatKhau() { return matKhau; }
    public void setMatKhau(String matKhau) { this.matKhau = matKhau; }

    public String getHoTen() { return hoTen; }
    public void setHoTen(String hoTen) { this.hoTen = hoTen; }

    public String getSdt() { return sdt; }
    public void setSdt(String sdt) { this.sdt = sdt; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getDiaChi() { return diaChi; }
    public void setDiaChi(String diaChi) { this.diaChi = diaChi; }

    public int getMaVaiTro() { return maVaiTro; }
    public void setMaVaiTro(int maVaiTro) { this.maVaiTro = maVaiTro; }

    public String getTenVaiTro() { return tenVaiTro; }
    public void setTenVaiTro(String tenVaiTro) { this.tenVaiTro = tenVaiTro; }

    public boolean isTrangThai() { return trangThai; }
    public void setTrangThai(boolean trangThai) { this.trangThai = trangThai; }
}
