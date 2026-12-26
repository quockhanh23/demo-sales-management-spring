package com.example.quanlybanhang.service;

import com.example.quanlybanhang.dto.ResetPassword;
import com.example.quanlybanhang.dto.UserDTO;
import com.example.quanlybanhang.models.User;

import java.util.Optional;

public interface UserService {

    Optional<User> findById(Long id);

    void delete(Long id);

    void checkLogin(String username, String password);

    Optional<User> findUserByUsername(String username);

    User resetPassword(String username, String pin);

    void changePassword(ResetPassword resetPassword, Long idUser);

    UserDTO updateInformation(UserDTO userDTO, Long idUser);

    void checkRoleAdmin(Long idUser);

    void validateUser(User user);


    User checkExistUser(Long idUser);

    /**
     * Chỉ cho phép khi idUser là chủ sở hữu dữ liệu (idOwner) hoặc là admin.
     */
    void checkOwnerOrAdmin(Long idUser, Long idOwner);

    /**
     * User phải tồn tại và không bị cấm (dùng cho các thao tác mua hàng).
     */
    User checkActiveUser(Long idUser);

    /**
     * Giống checkActiveUser nhưng khoá dòng user (phải gọi trong transaction)
     * để các thao tác giỏ hàng / đặt hàng của cùng 1 user không chạy chồng lên nhau.
     */
    User lockActiveUser(Long idUser);

    void banUser(Long idAdmin, Long idUser);

    void unbanUser(Long idAdmin, Long idUser);
}
