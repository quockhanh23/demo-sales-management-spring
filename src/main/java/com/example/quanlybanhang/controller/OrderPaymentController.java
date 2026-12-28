package com.example.quanlybanhang.controller;

import com.example.quanlybanhang.dto.AdminOrderDTO;
import com.example.quanlybanhang.dto.AdminOrderFilter;
import com.example.quanlybanhang.common.CommonUtils;
import com.example.quanlybanhang.common.OrderPaymentStatus;
import com.example.quanlybanhang.dto.ReturnReasonRequest;
import com.example.quanlybanhang.models.OrderPayment;
import com.example.quanlybanhang.models.OrderPaymentHistory;
import com.example.quanlybanhang.repository.OrderPaymentHistoryRepository;
import com.example.quanlybanhang.service.OrderPaymentService;
import com.example.quanlybanhang.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class OrderPaymentController {

    private final UserService userService;
    private final OrderPaymentService orderPaymentService;
    private final OrderPaymentHistoryRepository orderPaymentHistoryRepository;

    /**
     * Đặt hàng từ giỏ, trả về đơn vừa tạo.
     */
    @PostMapping("/create-payment")
    public ResponseEntity<Object> createPayment(@RequestBody OrderPayment orderPayment) {
        OrderPayment orderPaymentResponse = orderPaymentService.createOrderPayment(orderPayment);
        return new ResponseEntity<>(orderPaymentResponse, HttpStatus.OK);
    }

    /**
     * Đổi trạng thái đơn; người mua chỉ được huỷ hoặc xác nhận đã nhận đơn của mình.
     */
    @PutMapping("/update-status-payment")
    public ResponseEntity<Object> updateStatusPayment(@RequestParam Long idOrderPayment,
                                                      @RequestParam OrderPaymentStatus status,
                                                      @RequestParam Long idUser) {
        OrderPayment orderPaymentResponse = orderPaymentService.updateStatusOrderPayment(idOrderPayment, status, idUser);
        return new ResponseEntity<>(orderPaymentResponse, HttpStatus.OK);
    }

    /**
     * Người mua gửi yêu cầu trả đơn đã giao, kèm lý do.
     */
    @PutMapping("/request-return")
    public ResponseEntity<Object> requestReturn(@RequestParam Long idOrderPayment, @RequestParam Long idUser,
                                                @RequestBody ReturnReasonRequest request) {
        return new ResponseEntity<>(orderPaymentService.requestReturn(idOrderPayment, idUser, request.getReason()), HttpStatus.OK);
    }

    /**
     * Admin từ chối yêu cầu trả hàng, kèm lý do.
     */
    @PutMapping("/reject-return")
    public ResponseEntity<Object> rejectReturn(@RequestParam Long idOrderPayment, @RequestParam Long idUser,
                                               @RequestBody ReturnReasonRequest request) {
        return new ResponseEntity<>(orderPaymentService.rejectReturn(idOrderPayment, idUser, request.getReason()), HttpStatus.OK);
    }

    /**
     * Đơn của user, mới nhất trước; không truyền trạng thái thì lấy tất cả.
     */
    @GetMapping("/get-all-order-payment")
    public ResponseEntity<Object> getAllOrderPaymentByIdUserAndOrderPaymentStatus
            (@RequestParam Long idUser, @RequestParam(required = false) OrderPaymentStatus orderPaymentStatus,
             @RequestParam(defaultValue = "0", required = false) int page,
             @RequestParam(defaultValue = "10", required = false) int size) {
        Page<OrderPayment> orderPaymentList = orderPaymentService
                .getAllOrderPaymentByIdUserAndOrderPaymentStatus(idUser, orderPaymentStatus, CommonUtils.toPageable(page, size));
        return new ResponseEntity<>(orderPaymentList, HttpStatus.OK);
    }

    /**
     * Đơn của mọi khách theo bộ lọc, chỉ dành cho admin.
     */
    @GetMapping("/get-all-payment")
    public ResponseEntity<Object> searchForAdmin(@RequestParam Long idUser, @ModelAttribute AdminOrderFilter filter,
                                                 @RequestParam(defaultValue = "0", required = false) int page,
                                                 @RequestParam(defaultValue = "10", required = false) int size) {
        userService.checkRoleAdmin(idUser);
        Page<AdminOrderDTO> orders = orderPaymentService.searchForAdmin(filter, CommonUtils.toPageable(page, size));
        return new ResponseEntity<>(orders, HttpStatus.OK);
    }

    /**
     * Chi tiết một đơn, chỉ chủ đơn hoặc admin được xem.
     */
    @GetMapping("/get-detail-order-payment")
    public ResponseEntity<Object> getDetailOrderPayment(@RequestParam Long idUser, @RequestParam Long idOrderPayment) {
        OrderPayment orderPayment = orderPaymentService.getDetailOrderPayment(idOrderPayment);
        userService.checkOwnerOrAdmin(idUser, orderPayment.getIdUser());
        return new ResponseEntity<>(orderPayment, HttpStatus.OK);
    }

    /**
     * Lịch sử của một đơn, cũ nhất trước; chỉ chủ đơn hoặc admin được xem.
     */
    @GetMapping("/get-all-history-order-payment")
    public ResponseEntity<Object> getAllHistoryOfOrderPayment
            (@RequestParam Long idUser, @RequestParam Long idOrderPayment) {
        OrderPayment orderPayment = orderPaymentService.getDetailOrderPayment(idOrderPayment);
        userService.checkOwnerOrAdmin(idUser, orderPayment.getIdUser());
        List<OrderPaymentHistory> orderPaymentHistories = orderPaymentHistoryRepository
                .getAllByIdOrderPaymentOrderByIdAsc(idOrderPayment);
        return new ResponseEntity<>(orderPaymentHistories, HttpStatus.OK);
    }
}
