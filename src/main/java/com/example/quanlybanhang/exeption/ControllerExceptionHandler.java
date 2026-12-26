package com.example.quanlybanhang.exeption;

import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@ControllerAdvice
public class ControllerExceptionHandler {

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
        message.setMessage(exception.getMessage());
        message.setDescription(request.getDescription(false));
        exception.printStackTrace();
        return new ResponseEntity<>(message, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    /**
     * Tham số sai kiểu (ví dụ idProduct=abc) hoặc body không phải JSON hợp lệ.
     * 2 loại này không phải ErrorResponse nên phải xử lý riêng, nếu không sẽ thành lỗi 500.
     */
    @ExceptionHandler({TypeMismatchException.class, HttpMessageNotReadableException.class})
    public ResponseEntity<ErrorMessage> badInputException(Exception exception, WebRequest request) {
        ErrorMessage message = new ErrorMessage();
        message.setStatusCode(HttpStatus.BAD_REQUEST.value());
        message.setMessage("Dữ liệu gửi lên không hợp lệ");
        message.setDescription(request.getDescription(false));
        exception.printStackTrace();
        return new ResponseEntity<>(message, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorMessage> maxUploadSizeException(MaxUploadSizeExceededException exception, WebRequest request) {
        ErrorMessage message = new ErrorMessage();
        message.setStatusCode(HttpStatus.BAD_REQUEST.value());
        message.setMessage("Ảnh vượt quá dung lượng tối đa 1MB");
        message.setDescription(request.getDescription(false));
        return new ResponseEntity<>(message, HttpStatus.BAD_REQUEST);
    }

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
