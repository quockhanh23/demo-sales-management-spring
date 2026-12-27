package com.example.quanlybanhang.service.impl;

import com.example.quanlybanhang.common.AddressStatus;
import com.example.quanlybanhang.constant.MessageConstants;
import com.example.quanlybanhang.exception.InvalidException;
import com.example.quanlybanhang.models.Address;
import com.example.quanlybanhang.repository.AddressRepository;
import com.example.quanlybanhang.repository.UserRepository;
import com.example.quanlybanhang.service.AddressService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AddressServiceImpl implements AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public void createAddress(Address address) {
        if (Objects.isNull(address.getIdUser())) {
            throw new InvalidException("Không tìm thấy idUser");
        }
        if (StringUtils.isEmpty(address.getProvince())) {
            throw new InvalidException("Bạn chưa nhập địa chỉ Tỉnh/Thành Phố");
        }
        if (StringUtils.isEmpty(address.getDistrict())) {
            throw new InvalidException("Bạn chưa nhập địa chỉ Quận/Huyện");
        }
        // Phường/xã được để trống: huyện đảo như Lý Sơn, Côn Đảo không có xã (giao diện bắt buộc chọn với các huyện còn lại)
        address.setWard(StringUtils.trimToNull(address.getWard()));
        if (StringUtils.isBlank(address.getAddress())) {
            throw new InvalidException("Bạn chưa nhập địa chỉ cụ thể");
        }
        if (address.getProvince().length() > 150 || address.getDistrict().length() > 150
                || StringUtils.length(address.getWard()) > 150) {
            throw new InvalidException("Tỉnh/Thành Phố, Quận/Huyện, Phường/Xã không quá 150 kí tự");
        }
        if (address.getAddress().length() > 300) {
            throw new InvalidException("Địa chỉ cụ thể không quá 300 kí tự");
        }
        lockUser(address.getIdUser());
        address.setId(null);
        List<Address> addressList = getAllByIdUser(address.getIdUser());
        // Địa chỉ đầu tiên của user được chọn làm mặc định
        address.setInUse(CollectionUtils.isEmpty(addressList));
        address.setCreatedAt(new Date());
        address.setStatus(AddressStatus.ACTIVE);
        addressRepository.save(address);
    }

    @Override
    @Transactional
    public void selectAddress(Long idUser, Long idAddress) {
        lockUser(idUser);
        Address address = getAddressOfUser(idUser, idAddress);
        List<Address> addressList = getAllByIdUser(idUser);
        Date now = new Date();
        addressList.forEach(item -> {
            boolean selected = item.getId().equals(address.getId());
            if (!Objects.equals(item.getInUse(), selected)) {
                item.setInUse(selected);
                item.setUpdatedAt(now);
            }
        });
        addressRepository.saveAll(addressList);
    }

    @Override
    public Address getDetailAddress(Long idAddress) {
        Optional<Address> addressOptional = addressRepository.findById(idAddress);
        if (addressOptional.isEmpty()) {
            throw new InvalidException("Không tìm thấy địa chỉ");
        } else {
            return addressOptional.get();
        }
    }

    @Override
    @Transactional
    public void deleteAddress(Long idUser, Long idAddress) {
        lockUser(idUser);
        Address address = getAddressOfUser(idUser, idAddress);
        boolean wasInUse = Boolean.TRUE.equals(address.getInUse());
        address.setStatus(AddressStatus.INACTIVE);
        address.setInUse(false);
        address.setUpdatedAt(new Date());
        addressRepository.save(address);
        // Xoá địa chỉ mặc định thì chuyển mặc định sang địa chỉ còn lại đầu tiên
        if (wasInUse) {
            getAllByIdUser(idUser).stream()
                    .filter(item -> !item.getId().equals(idAddress))
                    .findFirst()
                    .ifPresent(item -> {
                        item.setInUse(true);
                        item.setUpdatedAt(new Date());
                        addressRepository.save(item);
                    });
        }
    }

    @Override
    public List<Address> getAllByIdUser(Long idUser) {
        List<Address> addressList = addressRepository.getAllByIdUserAndStatus(idUser, AddressStatus.ACTIVE);
        if (CollectionUtils.isEmpty(addressList)) addressList = new ArrayList<>();
        return addressList;
    }

    /**
     * Khoá user để các thao tác địa chỉ của cùng 1 người chạy lần lượt, luôn chỉ có 1 địa chỉ mặc định.
     */
    private void lockUser(Long idUser) {
        userRepository.findByIdForUpdate(idUser)
                .orElseThrow(() -> new InvalidException(MessageConstants.NOT_FOUND_USER));
    }

    private Address getAddressOfUser(Long idUser, Long idAddress) {
        Address address = getDetailAddress(idAddress);
        if (!Objects.equals(address.getIdUser(), idUser) || AddressStatus.INACTIVE.equals(address.getStatus())) {
            throw new InvalidException("Không tìm thấy địa chỉ");
        }
        return address;
    }
}
