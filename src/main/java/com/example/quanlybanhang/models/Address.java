package com.example.quanlybanhang.models;

import com.example.quanlybanhang.common.AddressStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(indexes = @Index(columnList = "idUser, status"))
public class Address {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Date createdAt;
    private Date updatedAt;
    @Column(length = 300)
    private String address;
    @Column(length = 150)
    private String province;
    @Column(length = 150)
    private String district;
    @Column(length = 150)
    private String ward;
    // Người nhận hàng; null với địa chỉ tạo trước khi có 2 cột này (khi đó dùng thông tin người đặt)
    @Column(length = 100)
    private String receiverName;
    @Column(length = 20)
    private String receiverPhone;
    @NotNull
    private Long idUser;
    private Boolean inUse;
    @Column(length = 10)
    private AddressStatus status;
}
