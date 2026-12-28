package com.example.quanlybanhang.service.impl;

import com.example.quanlybanhang.constant.MessageConstants;
import com.example.quanlybanhang.constant.SalesManagementConstants;
import com.example.quanlybanhang.dto.ResetPassword;
import com.example.quanlybanhang.dto.UserDTO;
import com.example.quanlybanhang.exception.InvalidException;
import com.example.quanlybanhang.models.User;
import com.example.quanlybanhang.repository.UserRepository;
import com.example.quanlybanhang.service.UserService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.RandomStringUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Date;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final String INVALID_PHONE_MESSAGE = "Số điện thoại phải gồm đúng 10 chữ số";
    private static final Instant MIN_DATE_OF_BIRTH = Instant.parse("1900-01-01T00:00:00Z");

    private final UserRepository userRepository;

    @Override
    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    @Override
    public void checkLogin(String username, String password) {
        Optional<User> user = findUserByUsername(username);
        if (user.isEmpty()) {
            throw new InvalidException(MessageConstants.NOT_FOUND_USER);
        }
        if (StringUtils.isEmpty(password) || !password.equals(user.get().getPassword())) {
            throw new InvalidException(MessageConstants.WRONG_PASS);
        }
        // Kiểm tra tài khoản bị khoá luôn ở đây, không phải tìm user thêm lần nữa
        if (SalesManagementConstants.STATUS_USER_BANED.equals(user.get().getStatus())) {
            throw new InvalidException(MessageConstants.USER_HAS_BANED);
        }
    }

    @Override
    public Optional<User> findUserByUsername(String username) {
        Optional<User> user = userRepository.findUserByUsername(username);
        // Gõ thừa dấu cách ở đầu / cuối (bàn phím điện thoại hay tự thêm) thì vẫn tìm được
        if (user.isEmpty() && StringUtils.isNotBlank(username) && !username.equals(username.trim())) {
            return userRepository.findUserByUsername(username.trim());
        }
        return user;
    }

    @Override
    public User resetPassword(String username, String pin) {
        Optional<User> user = findUserByUsername(username);
        if (user.isEmpty()) {
            throw new InvalidException(MessageConstants.NOT_FOUND_USER);
        }
        if (StringUtils.isEmpty(pin) || !pin.equals(user.get().getPin())) {
            throw new InvalidException("Sai mã pin");
        }
        User userResponse = new User();
        String newPassword = RandomStringUtils.randomAlphanumeric(10);
        userResponse.setPassword(newPassword);
        user.get().setPassword(newPassword);
        user.get().setConfirmPassword(newPassword);
        user.get().setUpdatedAt(new Date());
        userRepository.save(user.get());
        return userResponse;
    }

    @Override
    public void changePassword(ResetPassword resetPassword, Long idUser) {
        User user = checkExistUser(idUser);
        if (StringUtils.isEmpty(resetPassword.getOldPassword())
                || !resetPassword.getOldPassword().equals(user.getPassword())) {
            throw new InvalidException("Mật khẩu cũ không đúng");
        }
        if (StringUtils.isEmpty(resetPassword.getNewPassword())) {
            throw new InvalidException("Bạn chưa nhập mật khẩu mới");
        } else if (resetPassword.getNewPassword().length() > 32 || resetPassword.getNewPassword().length() < 6) {
            throw new InvalidException("Mật khẩu phải từ 6 đến 32 kí tự");
        }
        if (!resetPassword.getNewPassword().equals(resetPassword.getConfirmPassword())) {
            throw new InvalidException("Xác nhận lại mật khẩu không đúng");
        }
        user.setPassword(resetPassword.getNewPassword());
        user.setConfirmPassword(resetPassword.getConfirmPassword());
        user.setUpdatedAt(new Date());
        userRepository.save(user);
    }

    @Override
    public UserDTO updateInformation(UserDTO userUpdate, Long idUser) {
        User user = checkExistUser(idUser);
        if (StringUtils.isNotEmpty(userUpdate.getPhone()) && !isValidPhone(userUpdate.getPhone())) {
            throw new InvalidException(INVALID_PHONE_MESSAGE);
        }
        if (!StringUtils.isEmpty(userUpdate.getFullName()) && userUpdate.getFullName().length() > 100) {
            throw new InvalidException("Họ tên vượt quá 100 kí tự");
        }
        if (StringUtils.isNotEmpty(userUpdate.getFullName())) {
            if (StringUtils.isBlank(userUpdate.getFullName())) {
                throw new InvalidException("Họ tên không được chỉ gồm dấu cách");
            }
            user.setFullName(userUpdate.getFullName().trim());
        }
        if (StringUtils.isNotEmpty(userUpdate.getPhone())) {
            user.setPhone(userUpdate.getPhone());
        }
        // Không gửi thì giữ giá trị cũ
        if (Objects.nonNull(userUpdate.getDateOfBirth())) {
            validateDateOfBirth(userUpdate.getDateOfBirth());
            user.setDateOfBirth(userUpdate.getDateOfBirth());
        }
        if (StringUtils.isNotEmpty(userUpdate.getAvatar())) {
            user.setAvatar(userUpdate.getAvatar());
        }
        user.setUpdatedAt(new Date());
        user = userRepository.save(user);
        UserDTO userDTO = new UserDTO();
        BeanUtils.copyProperties(user, userDTO);
        return userDTO;
    }

    @Override
    public void checkRoleAdmin(Long idUser) {
        Optional<User> user = findById(idUser);
        if (user.isEmpty()) {
            throw new InvalidException(MessageConstants.NOT_FOUND_USER);
        }
        if (!SalesManagementConstants.ROLE_ADMIN.equals(user.get().getRole())) {
            throw new InvalidException(MessageConstants.NOT_ADMIN);
        }
    }

    @Override
    public void validateUser(User user) {
        if (StringUtils.isBlank(user.getUsername())) {
            throw new InvalidException("Bạn chưa điền tên đăng nhập");
        }
        user.setUsername(user.getUsername().trim());
        if (!StringUtils.isEmpty(user.getUsername()) && user.getUsername().length() > 50) {
            throw new InvalidException("Tên đăng nhập vượt quá 50 kí tự");
        }
        Optional<User> userOptional = findUserByUsername(user.getUsername());
        if (userOptional.isPresent()) {
            throw new InvalidException("Tên đăng nhập đã tồn tại");
        }
        if (StringUtils.isEmpty(user.getPassword())
                || user.getPassword().length() > 32 || user.getPassword().length() < 6) {
            throw new InvalidException("Mật khẩu phải từ 6 đến 32 kí tự");
        }
        if (!user.getPassword().equals(user.getConfirmPassword())) {
            throw new InvalidException("Xác nhận lại mật khẩu không đúng");
        }
        if (!isValidPhone(user.getPhone())) {
            throw new InvalidException(INVALID_PHONE_MESSAGE);
        }
        if (StringUtils.isEmpty(user.getPin()) || !user.getPin().matches("\\d{8}")) {
            throw new InvalidException("Mã pin phải gồm đúng 8 chữ số");
        }
        if (StringUtils.isBlank(user.getFullName())) {
            throw new InvalidException("Bạn chưa nhập họ tên đầy đủ");
        }
        user.setFullName(user.getFullName().trim());
        if (user.getFullName().length() > 100) {
            throw new InvalidException("Họ tên vượt quá 100 kí tự");
        }
        // Ngày sinh không bắt buộc
        if (Objects.nonNull(user.getDateOfBirth())) validateDateOfBirth(user.getDateOfBirth());
        user.setStatus(SalesManagementConstants.STATUS_ACTIVE);
        // Đăng ký công khai luôn là người mua, không cho tự gán quyền admin
        user.setRole(SalesManagementConstants.ROLE_BUYER);
        user.setId(null);
        user.setCreatedAt(new Date());
        try {
            userRepository.save(user);
        } catch (DataIntegrityViolationException e) {
            // 2 request đăng ký cùng username đồng thời: request sau bị ràng buộc unique chặn lại
            throw new InvalidException("Tên đăng nhập đã tồn tại");
        }
    }

    /**
     * Ngày sinh phải từ năm 1900 và không ở tương lai.
     */
    private void validateDateOfBirth(Date dateOfBirth) {
        if (dateOfBirth.after(new Date())) {
            throw new InvalidException("Ngày sinh không được ở tương lai");
        }
        // Gõ thiếu số của năm (ví dụ 0199) vẫn là ngày hợp lệ với trình duyệt
        if (dateOfBirth.toInstant().isBefore(MIN_DATE_OF_BIRTH)) {
            throw new InvalidException("Ngày sinh phải từ năm 1900 trở đi");
        }
    }

    /**
     * Số điện thoại gồm đúng 10 chữ số.
     */
    private boolean isValidPhone(String phone) {
        return StringUtils.isNotEmpty(phone) && phone.matches("\\d{10}");
    }

    @Override
    public User checkExistUser(Long idUser) {
        Optional<User> user = findById(idUser);
        if (user.isEmpty()) {
            throw new InvalidException(MessageConstants.NOT_FOUND_USER);
        } else {
            return user.get();
        }
    }

    @Override
    public void checkOwnerOrAdmin(Long idUser, Long idOwner) {
        User user = checkExistUser(idUser);
        if (!idUser.equals(idOwner) && !SalesManagementConstants.ROLE_ADMIN.equals(user.getRole())) {
            throw new InvalidException("Bạn không có quyền truy cập dữ liệu này");
        }
    }

    @Override
    public User lockActiveUser(Long idUser) {
        User user = userRepository.findByIdForUpdate(idUser)
                .orElseThrow(() -> new InvalidException(MessageConstants.NOT_FOUND_USER));
        if (SalesManagementConstants.STATUS_USER_BANED.equals(user.getStatus())) {
            throw new InvalidException(MessageConstants.USER_HAS_BANED);
        }
        return user;
    }

    @Override
    public void banUser(Long idAdmin, Long idUser) {
        User admin = checkExistUser(idAdmin);
        if (!SalesManagementConstants.ROLE_ADMIN.equals(admin.getRole())) {
            throw new InvalidException(MessageConstants.NOT_ADMIN);
        }
        if (idAdmin.equals(idUser)) {
            throw new InvalidException("Không thể tự cấm chính mình");
        }
        User user = checkExistUser(idUser);
        if (SalesManagementConstants.ROLE_ADMIN.equals(user.getRole())) {
            throw new InvalidException("Không thể cấm tài khoản admin");
        }
        user.setStatus(SalesManagementConstants.STATUS_USER_BANED);
        userRepository.save(user);
    }

    @Override
    public void unbanUser(Long idAdmin, Long idUser) {
        User admin = checkExistUser(idAdmin);
        if (!SalesManagementConstants.ROLE_ADMIN.equals(admin.getRole())) {
            throw new InvalidException(MessageConstants.NOT_ADMIN);
        }
        User user = checkExistUser(idUser);
        user.setStatus(SalesManagementConstants.STATUS_ACTIVE);
        userRepository.save(user);
    }
}
