package com.example.quanlybanhang.service;

import com.example.quanlybanhang.dto.DashboardDTO;

public interface DashboardService {

    /**
     * Số liệu trang tổng quan của admin: doanh thu, các đơn cần xử lý, sản phẩm sắp hết và bán chạy.
     */
    DashboardDTO getDashboard();
}
