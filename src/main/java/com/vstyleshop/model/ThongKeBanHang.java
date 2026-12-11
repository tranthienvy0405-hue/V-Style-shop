package com.vstyleshop.model;

/** DTO tổng hợp số liệu thống kê bán hàng (5.2). */
public class ThongKeBanHang {
    private int tongDonHang;
    private int donChoDuyet;
    private int donDaDuyet;
    private int donDaHuy;
    private int soHoaDonHopLe;
    private int soHoaDonDaHuy;
    private int tongSanPhamDaBan;
    private long tongDoanhThu;

    public ThongKeBanHang() {
    }

    public int getTongDonHang() { return tongDonHang; }
    public void setTongDonHang(int tongDonHang) { this.tongDonHang = tongDonHang; }

    public int getDonChoDuyet() { return donChoDuyet; }
    public void setDonChoDuyet(int donChoDuyet) { this.donChoDuyet = donChoDuyet; }

    public int getDonDaDuyet() { return donDaDuyet; }
    public void setDonDaDuyet(int donDaDuyet) { this.donDaDuyet = donDaDuyet; }

    public int getDonDaHuy() { return donDaHuy; }
    public void setDonDaHuy(int donDaHuy) { this.donDaHuy = donDaHuy; }

    public int getSoHoaDonHopLe() { return soHoaDonHopLe; }
    public void setSoHoaDonHopLe(int soHoaDonHopLe) { this.soHoaDonHopLe = soHoaDonHopLe; }

    public int getSoHoaDonDaHuy() { return soHoaDonDaHuy; }
    public void setSoHoaDonDaHuy(int soHoaDonDaHuy) { this.soHoaDonDaHuy = soHoaDonDaHuy; }

    public int getTongSanPhamDaBan() { return tongSanPhamDaBan; }
    public void setTongSanPhamDaBan(int tongSanPhamDaBan) { this.tongSanPhamDaBan = tongSanPhamDaBan; }

    public long getTongDoanhThu() { return tongDoanhThu; }
    public void setTongDoanhThu(long tongDoanhThu) { this.tongDoanhThu = tongDoanhThu; }
}
