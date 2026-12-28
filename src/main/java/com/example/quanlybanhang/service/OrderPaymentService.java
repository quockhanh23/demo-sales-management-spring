package com.example.quanlybanhang.service;

import com.example.quanlybanhang.dto.AdminOrderDTO;
import com.example.quanlybanhang.dto.AdminOrderFilter;
import com.example.quanlybanhang.common.OrderPaymentStatus;
import com.example.quanlybanhang.models.OrderPayment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OrderPaymentService {

    /**
     * Đặt hàng: thanh toán giỏ (trừ kho, chốt giá) và tạo đơn trong cùng transaction.
     * Báo lỗi nếu giỏ đã được đặt, hoặc tổng tiền khách đang thấy khác tổng tiền thực tế.
     */
    OrderPayment createOrderPayment(OrderPayment orderPayment);

    /**
     * Đổi trạng thái đơn theo luồng cho phép và ghi lịch sử; huỷ hoặc trả hàng thì hoàn kho.
     * Người mua chỉ được huỷ hoặc xác nhận đã nhận đơn của chính mình.
     */
    OrderPayment updateStatusOrderPayment(Long idOrderPayment, OrderPaymentStatus status, Long idUser);

    /**
     * Người mua gửi yêu cầu trả đơn đã giao, mỗi đơn chỉ 1 lần; tồn kho chỉ được hoàn khi admin chuyển đơn sang ORDER_RETURN.
     */
    OrderPayment requestReturn(Long idOrderPayment, Long idUser, String reason);

    /**
     * Admin từ chối yêu cầu trả hàng, đơn vẫn là đã giao.
     */
    OrderPayment rejectReturn(Long idOrderPayment, Long idAdmin, String reason);

    /**
     * Lấy đơn theo id và cập nhật cờ quá hạn giao. Không tìm thấy thì báo lỗi.
     */
    OrderPayment getDetailOrderPayment(Long idOrderPayment);

    /** orderPaymentStatus = null: mọi trạng thái */
    Page<OrderPayment> getAllOrderPaymentByIdUserAndOrderPaymentStatus
            (Long idUser, OrderPaymentStatus orderPaymentStatus, Pageable pageable);

    /** Danh sách đơn của mọi khách cho admin, kèm tên người đặt */
    Page<AdminOrderDTO> searchForAdmin(AdminOrderFilter filter, Pageable pageable);

}
