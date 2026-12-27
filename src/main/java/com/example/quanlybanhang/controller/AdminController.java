package com.example.quanlybanhang.controller;

import com.example.quanlybanhang.common.CommonUtils;
import com.example.quanlybanhang.common.OrderPaymentStatus;
import com.example.quanlybanhang.constant.MessageConstants;
import com.example.quanlybanhang.constant.SalesManagementConstants;
import com.example.quanlybanhang.dto.UserDTO;
import com.example.quanlybanhang.exception.InvalidException;
import com.example.quanlybanhang.models.OrderPayment;
import com.example.quanlybanhang.models.User;
import com.example.quanlybanhang.repository.OrderPaymentRepository;
import com.example.quanlybanhang.repository.UserRepository;
import com.example.quanlybanhang.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final OrderPaymentRepository orderPaymentRepository;
    private final UserRepository userRepository;

    @GetMapping("/get-all-user")
    public ResponseEntity<Object> getAllUser(@RequestParam Long idAdmin,
                                             @RequestParam(defaultValue = "0", required = false) int page,
                                             @RequestParam(defaultValue = "10", required = false) int size) {
        User admin = userService.checkExistUser(idAdmin);
        if (!SalesManagementConstants.ROLE_ADMIN.equals(admin.getRole())) {
            throw new InvalidException(MessageConstants.NOT_ADMIN);
        }
        Page<UserDTO> userPage = userRepository
                .findAllByIdNotOrderByIdAsc(idAdmin, CommonUtils.toPageable(page, size))
                .map(user -> {
                    UserDTO userDTO = new UserDTO();
                    BeanUtils.copyProperties(user, userDTO);
                    return userDTO;
                });
        return new ResponseEntity<>(userPage, HttpStatus.OK);
    }

    @PostMapping("/user-action")
    public ResponseEntity<Object> userAction(@RequestParam Long idAdmin,
                                             @RequestParam Long idUser,
                                             @RequestParam String type) {
        if (SalesManagementConstants.STATUS_ACTIVE.equalsIgnoreCase(type)) {
            userService.unbanUser(idAdmin, idUser);
        } else if (SalesManagementConstants.STATUS_USER_BANED.equalsIgnoreCase(type)) {
            userService.banUser(idAdmin, idUser);
        } else {
            throw new InvalidException("Hành động không hợp lệ, chỉ nhận ACTIVE hoặc BANED");
        }
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @GetMapping("/order-waiting")
    public ResponseEntity<Object> getAllOrderWaiting(@RequestParam Long idAdmin) {
        userService.checkRoleAdmin(idAdmin);
        List<OrderPayment> orderPaymentList = orderPaymentRepository
                .getAllOrderPaymentByOrderPaymentStatusOrderByIdDesc(OrderPaymentStatus.ORDER_SUCCESSFUL);
        return new ResponseEntity<>(orderPaymentList, HttpStatus.OK);
    }
}
