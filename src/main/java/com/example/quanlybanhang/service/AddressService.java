package com.example.quanlybanhang.service;

import com.example.quanlybanhang.models.Address;

import java.util.List;

public interface AddressService {

    void createAddress(Address address);

    /**
     * Sửa địa chỉ. Đã có đơn dùng địa chỉ này thì giữ bản cũ cho đơn đó và lưu nội dung mới thành địa chỉ khác.
     */
    void updateAddress(Long idUser, Long idAddress, Address newAddress);

    void selectAddress(Long idUser, Long idAddress);

    Address getDetailAddress(Long idAddress);

    void deleteAddress(Long idUser, Long idAddress);

    List<Address> getAllByIdUser(Long idUser);
}
