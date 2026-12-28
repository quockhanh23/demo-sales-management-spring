package com.example.quanlybanhang.controller;

import org.apache.commons.lang3.StringUtils;
import com.example.quanlybanhang.service.DashboardService;
import com.example.quanlybanhang.common.CommonUtils;
import com.example.quanlybanhang.constant.MessageConstants;
import com.example.quanlybanhang.constant.SalesManagementConstants;
import com.example.quanlybanhang.dto.UserDTO;
import com.example.quanlybanhang.exception.InvalidException;
import com.example.quanlybanhang.models.User;
import com.example.quanlybanhang.repository.UserRepository;
import com.example.quanlybanhang.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final DashboardService dashboardService;

    /**
     * Số liệu trang tổng quan, chỉ dành cho admin.
     */
    @GetMapping("/dashboard")
    public ResponseEntity<Object> getDashboard(@RequestParam Long idAdmin) {
        userService.checkRoleAdmin(idAdmin);
        return new ResponseEntity<>(dashboardService.getDashboard(), HttpStatus.OK);
    }

    /**
     * Danh sách user trừ admin đang xem, tìm theo từ khoá và trạng thái; chỉ dành cho admin.
     */
    @GetMapping("/get-all-user")
    public ResponseEntity<Object> getAllUser(@RequestParam Long idAdmin,
                                             @RequestParam(required = false) String keyword,
                                             @RequestParam(required = false) String status,
                                             @RequestParam(defaultValue = "0", required = false) int page,
                                             @RequestParam(defaultValue = "10", required = false) int size) {
        User admin = userService.checkExistUser(idAdmin);
        if (!SalesManagementConstants.ROLE_ADMIN.equals(admin.getRole())) {
            throw new InvalidException(MessageConstants.NOT_ADMIN);
        }
        Page<UserDTO> userPage = userRepository
                .searchForAdmin(idAdmin, CommonUtils.toLikeKeyword(keyword), StringUtils.trimToNull(status),
                        CommonUtils.toPageable(page, size))
                .map(user -> {
                    UserDTO userDTO = new UserDTO();
                    BeanUtils.copyProperties(user, userDTO);
                    return userDTO;
                });
        return new ResponseEntity<>(userPage, HttpStatus.OK);
    }

    /**
     * Cấm (type = BANED) hoặc bỏ cấm (type = ACTIVE) một user.
     */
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
}
