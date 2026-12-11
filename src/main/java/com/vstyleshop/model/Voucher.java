package com.vstyleshop.model;

import java.time.LocalDateTime;

public class Voucher {
    public static final String LOAI_PERCENT = "PERCENT";
    public static final String LOAI_AMOUNT = "AMOUNT";

    private String maVoucher;
    private String moTa;
    private String loaiGiam;
    private long giaTriGiam;
    private long donToiThieu;
    private Long giamToiDa;
    private int soLuong;
    private LocalDateTime ngayHetHan;
    private boolean trangThai;

    public Voucher() {}

    /** Tính số tiền được giảm dựa trên tổng tiền hàng tạm tính. */
    public long tinhSoTienGiam(long tamTinh) {
        if (tamTinh < donToiThieu) {
            return 0;
        }
        long giam = 0;
        if (LOAI_PERCENT.equalsIgnoreCase(loaiGiam)) {
            giam = (tamTinh * giaTriGiam) / 100;
            if (giamToiDa != null && giam > giamToiDa) {
                giam = giamToiDa;
            }
        } else if (LOAI_AMOUNT.equalsIgnoreCase(loaiGiam)) {
            giam = giaTriGiam;
        }
        return Math.min(giam, tamTinh);
    }

    // Getters & Setters
    public String getMaVoucher() { return maVoucher; }
    public void setMaVoucher(String maVoucher) { this.maVoucher = maVoucher; }

    public String getMoTa() { return moTa; }
    public void setMoTa(String moTa) { this.moTa = moTa; }

    public String getLoaiGiam() { return loaiGiam; }
    public void setLoaiGiam(String loaiGiam) { this.loaiGiam = loaiGiam; }

    public long getGiaTriGiam() { return giaTriGiam; }
    public void setGiaTriGiam(long giaTriGiam) { this.giaTriGiam = giaTriGiam; }

    public long getDonToiThieu() { return donToiThieu; }
    public void setDonToiThieu(long donToiThieu) { this.donToiThieu = donToiThieu; }

    public Long getGiamToiDa() { return giamToiDa; }
    public void setGiamToiDa(Long giamToiDa) { this.giamToiDa = giamToiDa; }

    public int getSoLuong() { return soLuong; }
    public void setSoLuong(int soLuong) { this.soLuong = soLuong; }

    public LocalDateTime getNgayHetHan() { return ngayHetHan; }
    public void setNgayHetHan(LocalDateTime ngayHetHan) { this.ngayHetHan = ngayHetHan; }

    public boolean isTrangThai() { return trangThai; }
    public void setTrangThai(boolean trangThai) { this.trangThai = trangThai; }
}