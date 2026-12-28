package com.example.quanlybanhang.exception;

/**
 * Giỏ hàng đã được tạo đơn trước đó (ví dụ khách đặt lại sau khi mất mạng). Trả về 409 để giao diện
 * phân biệt với lỗi đặt hàng thật và dẫn khách tới danh sách đơn.
 */
public class OrderAlreadyExistsException extends RuntimeException {
    /**
     * Tạo lỗi với thông báo cố định cho người dùng.
     */
    public OrderAlreadyExistsException() {
        super("Giỏ hàng này đã được đặt hàng trước đó");
    }
}
