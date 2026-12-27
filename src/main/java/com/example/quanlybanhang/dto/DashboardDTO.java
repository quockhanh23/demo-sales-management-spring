package com.example.quanlybanhang.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Số liệu trang tổng quan. Doanh thu tính theo ngày giao, chỉ gồm đơn đã giao và không bị trả */
public record DashboardDTO(BigDecimal revenueToday,
                           BigDecimal revenueThisMonth,
                           List<DailyRevenue> dailyRevenues,
                           long waitingConfirmOrders,
                           long returnRequestedOrders,
                           long overdueOrders,
                           long lowStockProducts,
                           List<BestSeller> bestSellers) {

    public record DailyRevenue(LocalDate date, BigDecimal revenue) {
    }

    public record BestSeller(Long id, String productName, String imageUrl, boolean deleted, long soldQuantity) {
    }
}
