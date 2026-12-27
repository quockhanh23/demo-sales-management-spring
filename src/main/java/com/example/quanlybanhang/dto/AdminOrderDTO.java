package com.example.quanlybanhang.dto;

import com.example.quanlybanhang.common.OrderPaymentStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/** Một dòng trong danh sách đơn của admin: thông tin đơn kèm người đặt */
@Getter
@Setter
@NoArgsConstructor
public class AdminOrderDTO {
    private Long id;
    private Long idUser;
    private Long idShoppingCart;
    private String totalOrderAmount;
    private Date estimatedDelivery;
    private boolean estimatedOverdue;
    private Date createdAt;
    private OrderPaymentStatus orderPaymentStatus;
    private Date returnRequestedAt;
    private Date returnRejectedAt;
    private String customerName;
    private String customerUsername;
}
