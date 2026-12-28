package com.example.quanlybanhang.service.impl;

import com.example.quanlybanhang.common.CommonUtils;
import com.example.quanlybanhang.common.OrderPaymentStatus;
import com.example.quanlybanhang.common.ProductFilter;
import com.example.quanlybanhang.common.ShoppingCartDetailStatus;
import com.example.quanlybanhang.constant.SalesManagementConstants;
import com.example.quanlybanhang.dto.DashboardDTO;
import com.example.quanlybanhang.models.Product;
import com.example.quanlybanhang.repository.OrderPaymentRepository;
import com.example.quanlybanhang.repository.OrderPaymentRepository.DeliveredAmount;
import com.example.quanlybanhang.repository.OrderPaymentRepository.SoldProduct;
import com.example.quanlybanhang.repository.ProductRepository;
import com.example.quanlybanhang.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@Service
@RequiredArgsConstructor
public class DashboardServiceImpl implements DashboardService {

    private static final int CHART_DAYS = 7;
    private static final int BEST_SELLER_SIZE = 5;

    private final OrderPaymentRepository orderPaymentRepository;
    private final ProductRepository productRepository;

    @Override
    public DashboardDTO getDashboard() {
        LocalDate today = LocalDate.now();
        LocalDate firstChartDay = today.minusDays(CHART_DAYS - 1);
        LocalDate firstDayOfMonth = today.withDayOfMonth(1);
        LocalDate from = firstChartDay.isBefore(firstDayOfMonth) ? firstChartDay : firstDayOfMonth;
        Map<LocalDate, BigDecimal> revenues = getRevenueByDay(from);

        BigDecimal revenueThisMonth = revenues.entrySet().stream()
                .filter(entry -> !entry.getKey().isBefore(firstDayOfMonth))
                .map(Map.Entry::getValue).reduce(BigDecimal.ZERO, BigDecimal::add);
        // Ngày không có đơn vẫn có cột 0 đồng
        List<DashboardDTO.DailyRevenue> dailyRevenues = IntStream.range(0, CHART_DAYS)
                .mapToObj(firstChartDay::plusDays)
                .map(day -> new DashboardDTO.DailyRevenue(day, revenues.getOrDefault(day, BigDecimal.ZERO))).toList();

        return new DashboardDTO(
                revenues.getOrDefault(today, BigDecimal.ZERO),
                revenueThisMonth,
                dailyRevenues,
                orderPaymentRepository.countByOrderPaymentStatus(OrderPaymentStatus.ORDER_SUCCESSFUL),
                orderPaymentRepository.countByOrderPaymentStatusAndReturnRequestedAtIsNotNull(
                        OrderPaymentStatus.DELIVERY_SUCCESSFUL),
                orderPaymentRepository.countByOrderPaymentStatusInAndEstimatedDeliveryBefore(
                        List.of(OrderPaymentStatus.ORDER_SUCCESSFUL, OrderPaymentStatus.ORDER_CONFIRM),
                        CommonUtils.startOfDay(today)),
                productRepository.countByStatusAndQuantity(
                        SalesManagementConstants.STATUS_ACTIVE, 1, ProductFilter.LOW_STOCK_MAX),
                getBestSellers());
    }

    /**
     * Doanh thu theo ngày giao, tính từ ngày from; ngày không có đơn thì không có trong Map.
     */
    private Map<LocalDate, BigDecimal> getRevenueByDay(LocalDate from) {
        ZoneId zone = ZoneId.systemDefault();
        return orderPaymentRepository
                .findDeliveredAmounts(OrderPaymentStatus.DELIVERY_SUCCESSFUL, CommonUtils.startOfDay(from)).stream()
                .collect(Collectors.toMap(
                        item -> new Date(item.getDeliveredAt().getTime()).toInstant().atZone(zone).toLocalDate(),
                        this::toAmount, BigDecimal::add));
    }

    /**
     * Đọc số tiền của đơn; không đọc được thì tính là 0.
     */
    private BigDecimal toAmount(DeliveredAmount item) {
        try {
            // Dữ liệu cũ có thể lưu dạng 1,500,000
            return new BigDecimal(item.getAmount().replace(",", "").trim());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    /**
     * Các sản phẩm bán chạy nhất, kèm tên và ảnh hiện tại.
     */
    private List<DashboardDTO.BestSeller> getBestSellers() {
        List<SoldProduct> soldProducts = orderPaymentRepository.findBestSellers(ShoppingCartDetailStatus.IN_CART,
                OrderPaymentStatus.DELIVERY_SUCCESSFUL, PageRequest.of(0, BEST_SELLER_SIZE));
        Map<Long, Product> products = productRepository
                .findAllByIdProductIn(soldProducts.stream().map(SoldProduct::getIdProduct).toList())
                .stream().collect(Collectors.toMap(Product::getIdProduct, Function.identity()));
        return soldProducts.stream().filter(sold -> products.containsKey(sold.getIdProduct())).map(sold -> {
            Product product = products.get(sold.getIdProduct());
            return new DashboardDTO.BestSeller(product.getIdProduct(), product.getProductName(),
                    CommonUtils.convertToImageUrl(product.getImage()), product.isDelete(), sold.getSoldQuantity());
        }).toList();
    }
}
