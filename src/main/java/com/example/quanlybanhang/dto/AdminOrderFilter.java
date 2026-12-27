package com.example.quanlybanhang.dto;

import com.example.quanlybanhang.common.OrderPaymentStatus;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/** Bộ lọc danh sách đơn của admin (query params); trường nào bỏ trống thì không lọc theo trường đó */
@Getter
@Setter
@NoArgsConstructor
public class AdminOrderFilter {
    private OrderPaymentStatus orderPaymentStatus;
    /** Chỉ lấy đơn đang chờ duyệt trả hàng */
    private boolean returnRequested;
    /** Chỉ lấy đơn chưa giao xong mà đã qua ngày giao dự kiến */
    private boolean overdue;
    /** Mã đơn hàng (đúng cả mã), hoặc một phần họ tên / tên đăng nhập của người đặt */
    private String keyword;
    private Long idCustomer;
    /** Ngày đặt, tính cả 2 đầu */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fromDate;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate toDate;
}
