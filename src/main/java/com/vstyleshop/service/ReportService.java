package com.vstyleshop.service;

import com.vstyleshop.dao.ThongKeDao;
import com.vstyleshop.model.*;
import java.sql.SQLException;
import java.util.List;

/** Dịch vụ thống kê & báo cáo bán hàng (5.2 & 5.3 — chỉ Nhân viên bán hàng hợp lệ được xem). */
public class ReportService {
    private final ThongKeDao thongKeDao;

    public ReportService() {
        this(new ThongKeDao());
    }

    public ReportService(ThongKeDao thongKeDao) {
        this.thongKeDao = thongKeDao;
    }

    public ThongKeBanHang getSalesSummary(NguoiDung staff) {
        ProductService.requireStaff(staff);
        try {
            return thongKeDao.getSalesSummary();
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi thong ke doanh thu: " + e.getMessage(), e);
        }
    }

    public List<TopSanPhamBanChay> getTopSellingProducts(NguoiDung staff, int limit) {
        ProductService.requireStaff(staff);
        if (limit <= 0) {
            throw new BusinessException("Gioi han top san pham phai > 0.");
        }
        try {
            return thongKeDao.getTopSellingProducts(limit);
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi thong ke san pham ban chay: " + e.getMessage(), e);
        }
    }

    public List<SanPhamSapHet> getLowStockVariants(NguoiDung staff, int threshold) {
        ProductService.requireStaff(staff);
        if (threshold < 0) {
            throw new BusinessException("Nguong canh bao ton kho phai >= 0.");
        }
        try {
            return thongKeDao.getLowStockVariants(threshold);
        } catch (SQLException e) {
            throw new BusinessException("Loi CSDL khi kiem tra hang sap het: " + e.getMessage(), e);
        }
    }
}
