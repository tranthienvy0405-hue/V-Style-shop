package com.vstyleshop.model;

/** DTO cảnh báo biến thể sản phẩm có tồn kho thấp (5.3). */
public class SanPhamSapHet {
    private int maCTSP;
    private String maCodeSP;
    private String tenSP;
    private String tenLoai;
    private String kichCo;
    private String mauSac;
    private int soLuongTon;

    public SanPhamSapHet() {
    }

    public SanPhamSapHet(int maCTSP, String maCodeSP, String tenSP, String tenLoai,
                         String kichCo, String mauSac, int soLuongTon) {
        this.maCTSP = maCTSP;
        this.maCodeSP = maCodeSP;
        this.tenSP = tenSP;
        this.tenLoai = tenLoai;
        this.kichCo = kichCo;
        this.mauSac = mauSac;
        this.soLuongTon = soLuongTon;
    }

    public int getMaCTSP() { return maCTSP; }
    public void setMaCTSP(int maCTSP) { this.maCTSP = maCTSP; }

    public String getMaCodeSP() { return maCodeSP; }
    public void setMaCodeSP(String maCodeSP) { this.maCodeSP = maCodeSP; }

    public String getTenSP() { return tenSP; }
    public void setTenSP(String tenSP) { this.tenSP = tenSP; }

    public String getTenLoai() { return tenLoai; }
    public void setTenLoai(String tenLoai) { this.tenLoai = tenLoai; }

    public String getKichCo() { return kichCo; }
    public void setKichCo(String kichCo) { this.kichCo = kichCo; }

    public String getMauSac() { return mauSac; }
    public void setMauSac(String mauSac) { this.mauSac = mauSac; }

    public int getSoLuongTon() { return soLuongTon; }
    public void setSoLuongTon(int soLuongTon) { this.soLuongTon = soLuongTon; }
}
