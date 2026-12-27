package com.example.quanlybanhang.service;

import com.example.quanlybanhang.common.OrderPaymentStatus;
import com.example.quanlybanhang.models.OrderPayment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderPaymentService {

    OrderPayment createOrderPayment(OrderPayment orderPayment);

    OrderPayment updateStatusOrderPayment(Long idOrderPayment, OrderPaymentStatus status, Long idUser);

    /**
     * Người mua gửi yêu cầu trả đơn đã giao, mỗi đơn chỉ 1 lần; tồn kho chỉ được hoàn khi admin chuyển đơn sang ORDER_RETURN.
     */
    OrderPayment requestReturn(Long idOrderPayment, Long idUser, String reason);

    /**
     * Admin từ chối yêu cầu trả hàng, đơn vẫn là đã giao.
     */
    OrderPayment rejectReturn(Long idOrderPayment, Long idAdmin, String reason);

    /** Các đơn đang chờ duyệt trả hàng */
    Page<OrderPayment> getAllReturnRequested(Pageable pageable);

    OrderPayment getDetailOrderPayment(Long idOrderPayment);

    /** orderPaymentStatus = null: mọi trạng thái */
    Page<OrderPayment> getAllOrderPaymentByIdUserAndOrderPaymentStatus
            (Long idUser, OrderPaymentStatus orderPaymentStatus, Pageable pageable);

    Page<OrderPayment> getAllOrderPaymentByOrderPaymentStatus(OrderPaymentStatus orderPaymentStatus, Pageable pageable);

}
