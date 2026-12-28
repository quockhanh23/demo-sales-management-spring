package com.example.quanlybanhang.service;

import com.example.quanlybanhang.dto.ResetPassword;
import com.example.quanlybanhang.dto.UserDTO;
import com.example.quanlybanhang.models.User;

import java.util.Optional;

public interface UserService {

    /**
     * Tìm user theo id.
     */
    Optional<User> findById(Long id);

    /**
     * Kiểm tra đăng nhập; báo lỗi nếu sai tên đăng nhập, sai mật khẩu hoặc tài khoản bị cấm.
     */
    void checkLogin(String username, String password);

    /**
     * Tìm user theo tên đăng nhập, chấp nhận dấu cách thừa ở đầu / cuối.
     */
    Optional<User> findUserByUsername(String username);

    /**
     * Quên mật khẩu: đúng mã pin thì đặt mật khẩu ngẫu nhiên mới. User trả về chỉ chứa mật khẩu mới đó.
     */
    User resetPassword(String username, String pin);

    /**
     * Đổi mật khẩu, phải nhập đúng mật khẩu cũ.
     */
    void changePassword(ResetPassword resetPassword, Long idUser);

    /**
     * Sửa hồ sơ user; trường không gửi thì giữ giá trị cũ. Trả về thông tin sau khi sửa.
     */
    UserDTO updateInformation(UserDTO userDTO, Long idUser);

    /**
     * Báo lỗi nếu user không tồn tại hoặc không phải admin.
     */
    void checkRoleAdmin(Long idUser);

    /**
     * Đăng ký: kiểm tra dữ liệu và lưu luôn user mới vào DB với quyền người mua.
     */
    void validateUser(User user);


    /**
     * Lấy user theo id. Không tìm thấy thì báo lỗi.
     */
    User checkExistUser(Long idUser);

    /**
     * Chỉ cho phép khi idUser là chủ sở hữu dữ liệu (idOwner) hoặc là admin.
     */
    void checkOwnerOrAdmin(Long idUser, Long idOwner);

    /**
     * Kiểm tra user tồn tại, không bị cấm và khoá dòng user (phải gọi trong transaction)
     * để các thao tác giỏ hàng / đặt hàng của cùng 1 user không chạy chồng lên nhau.
     */
    User lockActiveUser(Long idUser);

    /**
     * Admin cấm user; không cấm được chính mình hoặc admin khác.
     */
    void banUser(Long idAdmin, Long idUser);

    /**
     * Admin bỏ cấm user.
     */
    void unbanUser(Long idAdmin, Long idUser);
}
