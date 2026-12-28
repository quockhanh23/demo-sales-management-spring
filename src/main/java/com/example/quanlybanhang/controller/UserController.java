package com.example.quanlybanhang.controller;

import com.example.quanlybanhang.constant.MessageConstants;
import com.example.quanlybanhang.dto.ResetPassword;
import com.example.quanlybanhang.dto.UserDTO;
import com.example.quanlybanhang.exception.InvalidException;
import com.example.quanlybanhang.models.User;
import com.example.quanlybanhang.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * Đăng ký tài khoản người mua.
     */
    @PostMapping("/register")
    public ResponseEntity<Object> createUser(@RequestBody User user) {
        userService.validateUser(user);
        return new ResponseEntity<>(user, HttpStatus.CREATED);
    }

    /**
     * Thông tin user, không kèm mật khẩu và mã pin.
     */
    @GetMapping("/getInformation")
    public ResponseEntity<Object> getInformation(@RequestParam Long idUser) {
        User user = userService.checkExistUser(idUser);
        user.setPassword(null);
        user.setConfirmPassword(null);
        user.setPin(null);
        return new ResponseEntity<>(user, HttpStatus.OK);
    }

    /**
     * Kiểm tra đăng nhập, đúng thì trả về 200 không có body.
     */
    @PostMapping("/login")
    public ResponseEntity<Object> login(@RequestBody User user) {
        userService.checkLogin(user.getUsername(), user.getPassword());
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * Quên mật khẩu: đúng tên đăng nhập và mã pin thì trả về mật khẩu mới.
     */
    @PutMapping("/reset-password")
    public ResponseEntity<Object> resetPassword(@RequestBody ResetPassword user) {
        // User ẩn password khi trả JSON, nên trả riêng mật khẩu mới (giữ tên trường "password")
        String newPassword = userService.resetPassword(user.getUsername(), user.getPin()).getPassword();
        return new ResponseEntity<>(Map.of("password", newPassword), HttpStatus.OK);
    }

    /**
     * Đổi mật khẩu, phải nhập đúng mật khẩu cũ.
     */
    @PutMapping("/change-password")
    public ResponseEntity<Object> changePassword(@RequestBody ResetPassword resetPassword,
                                                 @RequestParam Long idUser) {
        userService.changePassword(resetPassword, idUser);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * Sửa hồ sơ, trả về thông tin sau khi sửa.
     */
    @PutMapping("/update-information")
    public ResponseEntity<Object> updateInformation(@RequestBody UserDTO userDTO,
                                                    @RequestParam Long idUser) {
        UserDTO user = userService.updateInformation(userDTO, idUser);
        return new ResponseEntity<>(user, HttpStatus.OK);
    }

    /**
     * Tìm user theo tên đăng nhập. Không tìm thấy thì báo lỗi.
     */
    @GetMapping("/findByUserName")
    public ResponseEntity<Object> findByUserName(@RequestParam String username) {
        Optional<User> userOptional = userService.findUserByUsername(username);
        if (userOptional.isEmpty()) {
            throw new InvalidException(MessageConstants.NOT_FOUND_USER);
        }
        return new ResponseEntity<>(userOptional.get(), HttpStatus.OK);
    }
}
