-- =============================================================================
-- ĐỒ ÁN PTTK HTTT (841048) - NHÓM 2 - PHẦN A: V-STYLE SHOP
-- Hệ quản trị CSDL: Microsoft SQL Server (T-SQL)
-- Mô hình: Phương án A2 (8 bảng chuẩn 3NF)
-- =============================================================================

USE master;
GO

IF DB_ID (N'VStyleShop') IS NOT NULL BEGIN
ALTER DATABASE VStyleShop
SET
    SINGLE_USER
WITH
ROLLBACK IMMEDIATE;

DROP DATABASE VStyleShop;

END

CREATE DATABASE VStyleShop;
GO

USE VStyleShop;
GO

-- =============================================================================
-- PHẦN 1: TẠO CẤU TRÚC 8 BẢNG CHUẨN 3NF
-- =============================================================================

-- 1. Bảng VAI_TRO
CREATE TABLE VAI_TRO (
    MaVaiTro INT PRIMARY KEY,
    TenVaiTro NVARCHAR (50) NOT NULL CONSTRAINT UQ_VT_TenVaiTro UNIQUE
);
GO

-- 2. Bảng NGUOI_DUNG (Admin, Nhân viên bán hàng, Khách hàng)
CREATE TABLE NGUOI_DUNG (
    MaND INT IDENTITY (1, 1) PRIMARY KEY,
    TenDangNhap VARCHAR(50) NOT NULL CONSTRAINT UQ_ND_TenDangNhap UNIQUE,
    MatKhau VARCHAR(100) NOT NULL,
    HoTen NVARCHAR (100) NOT NULL,
    SDT VARCHAR(15) NOT NULL,
    Email VARCHAR(100) NULL,
    DiaChi NVARCHAR (255) NULL,
    MaVaiTro INT NOT NULL,
    TrangThai BIT NOT NULL CONSTRAINT DF_ND_TrangThai DEFAULT 1,
    CONSTRAINT FK_ND_VaiTro FOREIGN KEY (MaVaiTro) REFERENCES VAI_TRO (MaVaiTro)
);
GO

-- 3. Bảng LOAI_SAN_PHAM
CREATE TABLE LOAI_SAN_PHAM (
    MaLoai INT IDENTITY (1, 1) PRIMARY KEY,
    TenLoai NVARCHAR (100) NOT NULL CONSTRAINT UQ_LSP_TenLoai UNIQUE
);
GO

-- 4. Bảng SAN_PHAM (đã bỏ HinhAnh theo phương án Java Console CLI)
CREATE TABLE SAN_PHAM (
    MaSP INT IDENTITY (1, 1) PRIMARY KEY,
    MaCode VARCHAR(20) NOT NULL CONSTRAINT UQ_SP_MaCode UNIQUE,
    TenSP NVARCHAR (150) NOT NULL,
    MaLoai INT NOT NULL,
    GiaBan DECIMAL(15, 0) NOT NULL CONSTRAINT CK_SP_GiaBan CHECK (GiaBan >= 0),
    MoTa NVARCHAR (500) NULL,
    TrangThai BIT NOT NULL CONSTRAINT DF_SP_TrangThai DEFAULT 1,
    CONSTRAINT FK_SP_Loai FOREIGN KEY (MaLoai) REFERENCES LOAI_SAN_PHAM (MaLoai)
);
GO

-- 5. Bảng CHI_TIET_SAN_PHAM (Bổ sung cột SoLuongDatTruoc)
CREATE TABLE CHI_TIET_SAN_PHAM (
    MaCTSP INT IDENTITY (1, 1) PRIMARY KEY,
    MaSP INT NOT NULL,
    KichCo VARCHAR(10) NOT NULL CONSTRAINT CK_CTSP_KichCo CHECK (
        KichCo IN ('S', 'M', 'L', 'XL', 'XXL')
    ),
    MauSac NVARCHAR (50) NOT NULL,
    SoLuongTon INT NOT NULL CONSTRAINT CK_CTSP_SoLuongTon CHECK (SoLuongTon >= 0),
    SoLuongDatTruoc INT NOT NULL CONSTRAINT DF_CTSP_SoLuongDatTruoc DEFAULT 0,
    CONSTRAINT CK_CTSP_DatTruoc CHECK (SoLuongDatTruoc >= 0 AND SoLuongDatTruoc <= SoLuongTon),
    CONSTRAINT FK_CTSP_SanPham FOREIGN KEY (MaSP) REFERENCES SAN_PHAM (MaSP),
    CONSTRAINT UQ_CTSP_BienThe UNIQUE (MaSP, KichCo, MauSac)
);
GO

-- Bảng VOUCHER (Bổ sung mới)
CREATE TABLE VOUCHER (
    MaVoucher VARCHAR(20) PRIMARY KEY,
    MoTa NVARCHAR(200) NOT NULL,
    -- MaVoucher VARCHAR(20) NULL,
    SoTienGiam DECIMAL(15, 0) NOT NULL CONSTRAINT DF_DH_SoTienGiam DEFAULT 0,
    CONSTRAINT FK_DH_Voucher FOREIGN KEY (MaVoucher) REFERENCES VOUCHER (MaVoucher),
    LoaiGiam VARCHAR(20) NOT NULL CONSTRAINT CK_VC_LoaiGiam CHECK (LoaiGiam IN ('PERCENT', 'FIXED')),
    GiaTriGiam DECIMAL(15, 0) NOT NULL CONSTRAINT CK_VC_GiaTri CHECK (GiaTriGiam > 0),
    GiamToiDa DECIMAL(15, 0) NULL,
    DonToiThieu DECIMAL(15, 0) NOT NULL CONSTRAINT DF_VC_DonToiThieu DEFAULT 0,
    SoLuong INT NOT NULL CONSTRAINT CK_VC_SoLuong CHECK (SoLuong >= 0),
    NgayHetHan DATETIME2 NULL,
    TrangThai BIT NOT NULL CONSTRAINT DF_VC_TrangThai DEFAULT 1
);
GO

-- 6. Bảng DON_HANG (giữ đủ 3 cột thanh toán theo thống nhất nhóm)
CREATE TABLE DON_HANG (
    MaDH INT IDENTITY (1, 1) PRIMARY KEY,
    MaCode VARCHAR(20) NOT NULL CONSTRAINT UQ_DH_MaCode UNIQUE,
    MaKH INT NOT NULL,
    TenNguoiNhan NVARCHAR (100) NOT NULL,
    SDT VARCHAR(15) NOT NULL,
    DiaChiGiao NVARCHAR (255) NOT NULL,
    PhuongThucTT NVARCHAR (30) NOT NULL CONSTRAINT CK_DH_PTTT CHECK (
        PhuongThucTT IN (N'COD', N'Chuyển khoản')
    ),
    TrangThaiThanhToan NVARCHAR (30) NOT NULL CONSTRAINT CK_DH_TTTT CHECK (
        TrangThaiThanhToan IN (
            N'Chưa thanh toán',
            N'Đã thanh toán',
            N'Đã hoàn tiền'
        )
    ),
    NgayThanhToan DATETIME2 NULL,
    GhiChu NVARCHAR (255) NULL,
    TrangThai NVARCHAR (30) NOT NULL CONSTRAINT CK_DH_TrangThai CHECK (
        TrangThai IN (
            N'Chờ duyệt',
            N'Đã duyệt',
            N'Đã hủy'
        )
    ),
    NgayDat DATETIME2 NOT NULL CONSTRAINT DF_DH_NgayDat DEFAULT GETDATE (),
    MaNVXuLy INT NULL,
    NgayDuyet DATETIME2 NULL,
    NgayHuy DATETIME2 NULL,
    LyDoHuy NVARCHAR (255) NULL,
    CONSTRAINT FK_DH_KhachHang FOREIGN KEY (MaKH) REFERENCES NGUOI_DUNG (MaND),
    CONSTRAINT FK_DH_NhanVien FOREIGN KEY (MaNVXuLy) REFERENCES NGUOI_DUNG (MaND)
);
GO
IF COL_LENGTH('dbo.DON_HANG', 'MaVoucher') IS NULL
    ALTER TABLE dbo.DON_HANG ADD MaVoucher VARCHAR(20) NULL;
IF COL_LENGTH('dbo.DON_HANG', 'SoTienGiam') IS NULL
    ALTER TABLE dbo.DON_HANG ADD SoTienGiam DECIMAL(15, 0) NOT NULL DEFAULT 0;
GO
-- 7. Bảng CT_DON_HANG (tách từ mối kết hợp N-M Đặt mua)
CREATE TABLE CT_DON_HANG (
    MaCTDH INT IDENTITY (1, 1) PRIMARY KEY,
    MaDH INT NOT NULL,
    MaCTSP INT NOT NULL,
    SoLuong INT NOT NULL CONSTRAINT CK_CTDH_SoLuong CHECK (SoLuong > 0),
    DonGiaBan DECIMAL(15, 0) NOT NULL CONSTRAINT CK_CTDH_DonGia CHECK (DonGiaBan >= 0),
    CONSTRAINT FK_CTDH_DonHang FOREIGN KEY (MaDH) REFERENCES DON_HANG (MaDH),
    CONSTRAINT FK_CTDH_CTSP FOREIGN KEY (MaCTSP) REFERENCES CHI_TIET_SAN_PHAM (MaCTSP),
    CONSTRAINT UQ_CTDH_DH_CTSP UNIQUE (MaDH, MaCTSP)
);
GO

-- 8. Bảng HOA_DON_BAN (sinh 1-0..1 khi nhân viên duyệt đơn)
CREATE TABLE HOA_DON_BAN (
    MaHD INT IDENTITY (1, 1) PRIMARY KEY,
    MaCode VARCHAR(20) NOT NULL CONSTRAINT UQ_HDB_MaCode UNIQUE,
    MaDH INT NOT NULL,
    MaNV INT NOT NULL,
    NgayLap DATETIME2 NOT NULL CONSTRAINT DF_HDB_NgayLap DEFAULT GETDATE (),
    TrangThai NVARCHAR (30) NOT NULL CONSTRAINT CK_HDB_TrangThai CHECK (
        TrangThai IN (N'Hợp lệ', N'Đã hủy')
    ),
    NgayHuy DATETIME2 NULL,
    CONSTRAINT FK_HDB_DonHang FOREIGN KEY (MaDH) REFERENCES DON_HANG (MaDH),
    CONSTRAINT FK_HDB_NhanVien FOREIGN KEY (MaNV) REFERENCES NGUOI_DUNG (MaND),
    -- Đảm bảo 1 đơn hàng chỉ lập tối đa 1 hóa đơn
    CONSTRAINT UQ_HDB_MaDH UNIQUE (MaDH)
);
GO

-- =============================================================================
-- PHẦN 2: DỮ LIỆU DEMO ĐẦY ĐỦ 8 BẢNG
-- =============================================================================

-- 1. VAI_TRO
INSERT INTO
    VAI_TRO (MaVaiTro, TenVaiTro)
VALUES (1, N'Admin'),
    (2, N'Nhan vien ban hang'),
    (3, N'Khach hang');
GO

-- 2. NGUOI_DUNG (1 Admin, 2 Nhân viên, 3 Khách hàng)
SET IDENTITY_INSERT NGUOI_DUNG ON;

INSERT INTO
    NGUOI_DUNG (
        MaND,
        TenDangNhap,
        MatKhau,
        HoTen,
        SDT,
        Email,
        DiaChi,
        MaVaiTro,
        TrangThai
    )
VALUES (
        1,
        'admin',
        '123456',
        N'Nguyễn Văn Quý',
        '0901000001',
        'admin@vstyle.vn',
        N'273 An Dương Vương, Q.5, TP.HCM',
        1,
        1
    ),
    (
        2,
        'nv_quynh',
        '123456',
        N'Nguyễn Thị Quỳnh',
        '0901000002',
        'quynh@vstyle.vn',
        N'105 Nguyễn Trãi, Q.5, TP.HCM',
        2,
        1
    ),
    (
        3,
        'nv_vy',
        '123456',
        N'Trần Thiện Vỹ',
        '0901000003',
        'vy@vstyle.vn',
        N'42 Lê Hồng Phong, Q.10, TP.HCM',
        2,
        1
    ),
    (
        4,
        'kh_an',
        '123456',
        N'Nguyễn Minh An',
        '0912345001',
        'an.nm@gmail.com',
        N'18 Võ Văn Ngân, Thủ Đức, TP.HCM',
        3,
        1
    ),
    (
        5,
        'kh_binh',
        '123456',
        N'Lê Thanh Bình',
        '0912345002',
        'binh.lt@gmail.com',
        N'90 Phan Xích Long, Phú Nhuận',
        3,
        1
    ),
    (
        6,
        'kh_chi',
        '123456',
        N'Phạm Ngọc Chi',
        '0912345003',
        'chi.pn@gmail.com',
        N'120 Cách Mạng Tháng 8, Q.3',
        3,
        1
    );

SET IDENTITY_INSERT NGUOI_DUNG OFF;
GO

-- 3. LOAI_SAN_PHAM
SET IDENTITY_INSERT LOAI_SAN_PHAM ON;

INSERT INTO
    LOAI_SAN_PHAM (MaLoai, TenLoai)
VALUES (1, N'Áo thun'),
    (2, N'Áo sơ mi'),
    (3, N'Quần dài'),
    (4, N'Áo khoác');

SET IDENTITY_INSERT LOAI_SAN_PHAM OFF;
GO

-- 4. SAN_PHAM
SET IDENTITY_INSERT SAN_PHAM ON;

INSERT INTO
    SAN_PHAM (
        MaSP,
        MaCode,
        TenSP,
        MaLoai,
        GiaBan,
        MoTa,
        TrangThai
    )
VALUES (
        1,
        'SP001',
        N'Áo Thun Cổ Tròn Basic',
        1,
        189000,
        N'Cotton 100% co giãn 2 chiều, thấm hút mồ hôi',
        1
    ),
    (
        2,
        'SP002',
        N'Áo Polo Classic Pique',
        1,
        299000,
        N'Vải cá sấu mắt nhỏ thoáng mát, cổ bẻ thanh lịch',
        1
    ),
    (
        3,
        'SP003',
        N'Áo Sơ Mi Oxford Dài Tay',
        2,
        359000,
        N'Vải Oxford ít nhăn, phù hợp đi học và công sở',
        1
    ),
    (
        4,
        'SP004',
        N'Quần Jeans Slimfit',
        3,
        489000,
        N'Denim co giãn nhẹ, form gọn tôn dáng',
        1
    ),
    (
        5,
        'SP005',
        N'Quần Tây Công Sở',
        3,
        429000,
        N'Vải tuyết mưa đứng form, chống nhăn',
        1
    ),
    (
        6,
        'SP006',
        N'Áo Khoác Bomber Dù',
        4,
        599000,
        N'Vải dù 2 lớp trượt nước nhẹ, có túi trong',
        1
    );

SET IDENTITY_INSERT SAN_PHAM OFF;
GO

-- 5. CHI_TIET_SAN_PHAM (14 biến thể)
SET IDENTITY_INSERT CHI_TIET_SAN_PHAM ON;

INSERT INTO
    CHI_TIET_SAN_PHAM (
        MaCTSP,
        MaSP,
        KichCo,
        MauSac,
        SoLuongTon
    )
VALUES (1, 1, 'M', N'Trắng', 25),
    (2, 1, 'L', N'Đen', 18),
    (3, 1, 'XL', N'Xám', 3),
    (4, 2, 'M', N'Xanh Navy', 15),
    (5, 2, 'L', N'Đen', 2),
    (6, 2, 'XL', N'Trắng', 12),
    (7, 3, 'M', N'Trắng', 20),
    (8, 3, 'L', N'Xanh Nhạt', 14),
    (9, 4, 'L', N'Xanh Đậm', 16),
    (10, 4, 'XL', N'Đen', 9),
    (11, 5, 'M', N'Đen', 11),
    (12, 5, 'L', N'Xám Đậm', 0),
    (13, 6, 'L', N'Đen', 10),
    (14, 6, 'XL', N'Rêu', 7);

SET IDENTITY_INSERT CHI_TIET_SAN_PHAM OFF;
GO

-- 6. DON_HANG (6 đơn mẫu: 3 Đã duyệt, 1 Hủy sau duyệt, 1 Hủy trước duyệt, 1 Chờ duyệt)
SET IDENTITY_INSERT DON_HANG ON;

INSERT INTO
    DON_HANG (
        MaDH,
        MaCode,
        MaKH,
        TenNguoiNhan,
        SDT,
        DiaChiGiao,
        PhuongThucTT,
        TrangThaiThanhToan,
        NgayThanhToan,
        GhiChu,
        TrangThai,
        NgayDat,
        MaNVXuLy,
        NgayDuyet,
        NgayHuy,
        LyDoHuy
    )
VALUES (
        1,
        'DH001',
        4,
        N'Nguyễn Minh An',
        '0912345001',
        N'18 Võ Văn Ngân, Thủ Đức, TP.HCM',
        N'Chuyển khoản',
        N'Đã thanh toán',
        '2026-11-10 09:30:00',
        N'Giao giờ hành chính',
        N'Đã duyệt',
        '2026-11-10 09:20:00',
        2,
        '2026-11-10 10:15:00',
        NULL,
        NULL
    ),
    (
        2,
        'DH002',
        5,
        N'Lê Thanh Bình',
        '0912345002',
        N'90 Phan Xích Long, Phú Nhuận',
        N'COD',
        N'Đã thanh toán',
        '2026-11-20 14:00:00',
        NULL,
        N'Đã duyệt',
        '2026-11-18 14:10:00',
        2,
        '2026-11-18 15:20:00',
        NULL,
        NULL
    ),
    (
        3,
        'DH003',
        6,
        N'Phạm Ngọc Chi',
        '0912345003',
        N'120 Cách Mạng Tháng 8, Q.3',
        N'Chuyển khoản',
        N'Đã hoàn tiền',
        '2026-11-22 08:40:00',
        N'Khách cần gấp',
        N'Đã hủy',
        '2026-11-22 08:35:00',
        3,
        '2026-11-22 09:05:00',
        '2026-11-23 14:30:00',
        N'Khách đổi ý xin hủy sau khi đã duyệt đơn'
    ),
    (
        4,
        'DH004',
        4,
        N'Nguyễn Minh An',
        '0912345001',
        N'18 Võ Văn Ngân, Thủ Đức, TP.HCM',
        N'COD',
        N'Chưa thanh toán',
        NULL,
        NULL,
        N'Đã hủy',
        '2026-11-25 11:00:00',
        3,
        NULL,
        '2026-11-25 11:30:00',
        N'Khách đặt nhầm size trước khi duyệt'
    ),
    (
        5,
        'DH005',
        5,
        N'Lê Thanh Bình',
        '0912345002',
        N'90 Phan Xích Long, Phú Nhuận',
        N'COD',
        N'Chưa thanh toán',
        NULL,
        N'Gọi trước khi giao',
        N'Chờ duyệt',
        '2026-11-30 16:00:00',
        NULL,
        NULL,
        NULL,
        NULL
    ),
    (
        6,
        'DH006',
        6,
        N'Phạm Ngọc Chi',
        '0912345003',
        N'120 Cách Mạng Tháng 8, Q.3',
        N'COD',
        N'Chưa thanh toán',
        NULL,
        NULL,
        N'Đã duyệt',
        '2026-11-28 16:15:00',
        3,
        '2026-11-28 16:45:00',
        NULL,
        NULL
    );

SET IDENTITY_INSERT DON_HANG OFF;
GO

-- 7. CT_DON_HANG
SET IDENTITY_INSERT CT_DON_HANG ON;

INSERT INTO
    CT_DON_HANG (
        MaCTDH,
        MaDH,
        MaCTSP,
        SoLuong,
        DonGiaBan
    )
VALUES (1, 1, 1, 2, 189000),
    (2, 1, 4, 1, 299000),
    (3, 2, 7, 1, 359000),
    (4, 2, 9, 1, 489000),
    (5, 3, 13, 1, 599000),
    (6, 4, 2, 2, 189000),
    (7, 5, 5, 1, 299000),
    (8, 5, 11, 1, 429000),
    (9, 6, 8, 2, 359000),
    (10, 6, 14, 1, 599000);

SET IDENTITY_INSERT CT_DON_HANG OFF;
GO

-- 8. HOA_DON_BAN (4 hóa đơn ứng với các đơn đã từng được duyệt: DH001, DH002, DH003, DH006)
SET IDENTITY_INSERT HOA_DON_BAN ON;

INSERT INTO
    HOA_DON_BAN (
        MaHD,
        MaCode,
        MaDH,
        MaNV,
        NgayLap,
        TrangThai,
        NgayHuy
    )
VALUES (
        1,
        'HD001',
        1,
        2,
        '2026-11-10 10:15:00',
        N'Hợp lệ',
        NULL
    ),
    (
        2,
        'HD002',
        2,
        2,
        '2026-11-18 15:20:00',
        N'Hợp lệ',
        NULL
    ),
    (
        3,
        'HD003',
        3,
        3,
        '2026-11-22 09:05:00',
        N'Đã hủy',
        '2026-11-23 14:30:00'
    ),
    (
        4,
        'HD004',
        6,
        3,
        '2026-11-28 16:45:00',
        N'Hợp lệ',
        NULL
    );

SET IDENTITY_INSERT HOA_DON_BAN OFF;
GO

-- Dữ liệu mẫu VOUCHER
INSERT INTO VOUCHER (MaVoucher, MoTa, LoaiGiam, GiaTriGiam, GiamToiDa, DonToiThieu, SoLuong, NgayHetHan, TrangThai)
VALUES
    ('WELCOME10', N'Giảm 10% tối đa 50k cho đơn từ 200k', 'PERCENT', 10, 50000, 200000, 50, '2026-12-31 23:59:59', 1),
    ('VSTYLE50K', N'Giảm trực tiếp 50k cho đơn từ 500k', 'FIXED', 50000, NULL, 500000, 20, '2026-12-31 23:59:59', 1);
GO

-- Đồng bộ tồn giữ chỗ cho đơn DH005 đang ở trạng thái 'Chờ duyệt' (1 SP MaCTSP=5, 1 SP MaCTSP=11)
UPDATE CHI_TIET_SAN_PHAM SET SoLuongDatTruoc = 1 WHERE MaCTSP IN (5, 11);
GO

