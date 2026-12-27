package com.example.quanlybanhang.controller;

import com.example.quanlybanhang.models.Address;
import com.example.quanlybanhang.service.AddressService;
import com.example.quanlybanhang.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/address")
@RequiredArgsConstructor
public class AddressController {

    private final UserService userService;

    private final AddressService addressService;

    @GetMapping("/get-all-address-by-user")
    public ResponseEntity<Object> getAllAddressByUser(@RequestParam Long idUser) {
        userService.checkExistUser(idUser);
        List<Address> addressList = addressService.getAllByIdUser(idUser);
        return new ResponseEntity<>(addressList, HttpStatus.OK);
    }

    @GetMapping("/get-address-in-use")
    public ResponseEntity<Object> getAddressInUse(@RequestParam Long idUser) {
        userService.checkExistUser(idUser);
        List<Address> addressList = addressService.getAllByIdUser(idUser);
        Address address = new Address();
        if (!CollectionUtils.isEmpty(addressList)) {
            address = addressList.stream()
                    .filter(i -> Boolean.TRUE.equals(i.getInUse()))
                    .findFirst()
                    .orElse(addressList.get(0));
        }
        return new ResponseEntity<>(address, HttpStatus.OK);
    }

    /**
     * Lấy một địa chỉ theo id, kể cả địa chỉ đã xoá, để đơn hàng cũ vẫn hiển thị đúng nơi giao.
     */
    @GetMapping("/get-detail-address")
    public ResponseEntity<Object> getDetailAddress(@RequestParam Long idUser, @RequestParam Long idAddress) {
        Address address = addressService.getDetailAddress(idAddress);
        userService.checkOwnerOrAdmin(idUser, address.getIdUser());
        return new ResponseEntity<>(address, HttpStatus.OK);
    }

    @PostMapping("/create-address")
    public ResponseEntity<Object> createAddress(@RequestParam Long idUser,
                                                @RequestBody Address address) {
        userService.checkExistUser(idUser);
        address.setIdUser(idUser);
        addressService.createAddress(address);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PutMapping("/update-address")
    public ResponseEntity<Object> updateAddress(@RequestParam Long idUser, @RequestParam Long idAddress,
                                                @RequestBody Address address) {
        userService.checkExistUser(idUser);
        addressService.updateAddress(idUser, idAddress, address);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PutMapping("/select-address")
    public ResponseEntity<Object> selectAddress(@RequestParam Long idUser, @RequestParam Long idAddress) {
        userService.checkExistUser(idUser);
        addressService.selectAddress(idUser, idAddress);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @DeleteMapping("/delete-address")
    public ResponseEntity<Object> deleteAddress(@RequestParam Long idUser, @RequestParam Long idAddress) {
        userService.checkExistUser(idUser);
        addressService.deleteAddress(idUser, idAddress);
        return new ResponseEntity<>(HttpStatus.OK);
    }
}
