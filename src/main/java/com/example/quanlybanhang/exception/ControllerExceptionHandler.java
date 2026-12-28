package com.example.quanlybanhang.exception;

import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@ControllerAdvice
public class ControllerExceptionHandler {

    /**
     * Các lỗi không có hàm xử lý riêng: lỗi của Spring MVC giữ nguyên mã 4xx, còn lại trả về 500 với thông báo chung.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorMessage> handleUncaughtException(Exception exception, WebRequest request) {
        // Lỗi của Spring MVC (thiếu tham số, sai method, không thấy ảnh...)
        // đã có sẵn mã 4xx, giữ nguyên mã đó thay vì trả 500
        if (exception instanceof ErrorResponse errorResponse) {
            ErrorMessage message = new ErrorMessage();
            message.setStatusCode(errorResponse.getStatusCode().value());
            message.setMessage(exception.getMessage());
            message.setDescription(request.getDescription(false));
            return new ResponseEntity<>(message, errorResponse.getStatusCode());
        }
        ErrorMessage message = new ErrorMessage();
        message.setStatusCode(HttpStatus.INTERNAL_SERVER_ERROR.value());
        // Không trả nội dung lỗi (có thể chứa câu SQL) cho người dùng, chi tiết xem ở log
        message.setMessage("Hệ thống đang gặp sự cố, vui lòng thử lại sau");
        message.setDescription(request.getDescription(false));
        exception.printStackTrace();
        return new ResponseEntity<>(message, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    /**
     * Tham số sai kiểu (ví dụ idProduct=abc) hoặc body không phải JSON hợp lệ.
     * Xử lý riêng để không thành lỗi 500 hay lộ thông báo kỹ thuật (BindException: tham số của bộ lọc).
     */
    @ExceptionHandler({TypeMismatchException.class, BindException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<ErrorMessage> badInputException(Exception exception, WebRequest request) {
        ErrorMessage message = new ErrorMessage();
        message.setStatusCode(HttpStatus.BAD_REQUEST.value());
        message.setMessage("Dữ liệu gửi lên không hợp lệ");
        message.setDescription(request.getDescription(false));
        exception.printStackTrace();
        return new ResponseEntity<>(message, HttpStatus.BAD_REQUEST);
    }

    /**
     * 2 request cùng sửa / xoá 1 dòng (ví dụ bấm đúp nút xoá): request sau không còn dòng để thao tác.
     */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ErrorMessage> concurrentChangeException(ObjectOptimisticLockingFailureException exception,
                                                                  WebRequest request) {
        ErrorMessage message = new ErrorMessage();
        message.setStatusCode(HttpStatus.CONFLICT.value());
        message.setMessage("Dữ liệu vừa được thay đổi hoặc đã bị xoá, vui lòng tải lại trang");
        message.setDescription(request.getDescription(false));
        return new ResponseEntity<>(message, HttpStatus.CONFLICT);
    }

    /**
     * Giỏ hàng đã được đặt trước đó: trả về 409.
     */
    @ExceptionHandler(OrderAlreadyExistsException.class)
    public ResponseEntity<ErrorMessage> orderAlreadyExistsException(OrderAlreadyExistsException exception, WebRequest request) {
        ErrorMessage message = new ErrorMessage();
        message.setStatusCode(HttpStatus.CONFLICT.value());
        message.setMessage(exception.getMessage());
        message.setDescription(request.getDescription(false));
        return new ResponseEntity<>(message, HttpStatus.CONFLICT);
    }

    /**
     * Ảnh tải lên vượt quá dung lượng cho phép: trả về 400.
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorMessage> maxUploadSizeException(MaxUploadSizeExceededException exception, WebRequest request) {
        ErrorMessage message = new ErrorMessage();
        message.setStatusCode(HttpStatus.BAD_REQUEST.value());
        message.setMessage("Ảnh vượt quá dung lượng tối đa 1MB");
        message.setDescription(request.getDescription(false));
        return new ResponseEntity<>(message, HttpStatus.BAD_REQUEST);
    }

    /**
     * Lỗi nghiệp vụ hoặc dữ liệu không hợp lệ: trả về 400 kèm thông báo cho người dùng.
     */
    @ExceptionHandler(InvalidException.class)
    public ResponseEntity<ErrorMessage> badRequestException(InvalidException exception, WebRequest request) {
        ErrorMessage message = new ErrorMessage();
        message.setStatusCode(HttpStatus.BAD_REQUEST.value());
        message.setMessage(exception.getMessage());
        message.setDescription(request.getDescription(false));
        exception.printStackTrace();
        return new ResponseEntity<>(message, HttpStatus.BAD_REQUEST);
    }
}
