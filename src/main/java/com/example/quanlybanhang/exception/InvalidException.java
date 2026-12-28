package com.example.quanlybanhang.exception;

public class InvalidException extends RuntimeException {
    /**
     * msg: thông báo lỗi, được trả nguyên văn cho người dùng.
     */
    public InvalidException(String msg) {
        super(msg);
    }
}
