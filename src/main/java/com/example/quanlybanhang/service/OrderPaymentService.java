package com.example.quanlybanhang.service;

import com.example.quanlybanhang.common.OrderPaymentStatus;
import com.example.quanlybanhang.models.OrderPayment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderPaymentService {

    OrderPayment createOrderPayment(OrderPayment orderPayment);

    OrderPayment updateStatusOrderPayment(Long idOrderPayment, OrderPaymentStatus status, Long idUser);

    OrderPayment getDetailOrderPayment(Long idOrderPayment);

    /** orderPaymentStatus = null: mọi trạng thái */
    Page<OrderPayment> getAllOrderPaymentByIdUserAndOrderPaymentStatus
            (Long idUser, OrderPaymentStatus orderPaymentStatus, Pageable pageable);

    Page<OrderPayment> getAllOrderPaymentByOrderPaymentStatus(OrderPaymentStatus orderPaymentStatus, Pageable pageable);

}
