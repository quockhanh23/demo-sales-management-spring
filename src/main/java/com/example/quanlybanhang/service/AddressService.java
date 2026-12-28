package com.example.quanlybanhang.service;

import com.example.quanlybanhang.models.Address;

import java.util.List;

public interface AddressService {

    /**
     * Kiểm tra và lưu địa chỉ mới cho address.idUser; địa chỉ đầu tiên của user được chọn làm mặc định.
     */
    void createAddress(Address address);

    /**
     * Sửa địa chỉ. Đã có đơn dùng địa chỉ này thì giữ bản cũ cho đơn đó và lưu nội dung mới thành địa chỉ khác.
     */
    void updateAddress(Long idUser, Long idAddress, Address newAddress);

    /**
     * Chọn địa chỉ mặc định của user, các địa chỉ còn lại thôi làm mặc định.
     */
    void selectAddress(Long idUser, Long idAddress);

    /**
     * Lấy địa chỉ theo id, kể cả địa chỉ đã xoá. Không tìm thấy thì báo lỗi.
     */
    Address getDetailAddress(Long idAddress);

    /**
     * Xoá mềm địa chỉ của user. Xoá địa chỉ mặc định thì địa chỉ còn lại đầu tiên thành mặc định.
     */
    void deleteAddress(Long idUser, Long idAddress);

    /**
     * Các địa chỉ chưa xoá của user; không có thì trả về danh sách rỗng.
     */
    List<Address> getAllByIdUser(Long idUser);
}
