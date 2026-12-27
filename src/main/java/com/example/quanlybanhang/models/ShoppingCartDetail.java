package com.example.quanlybanhang.models;

import com.example.quanlybanhang.common.ShoppingCartDetailStatus;
import jakarta.persistence.*;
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
@Table(indexes = @Index(columnList = "idShoppingCart, idProduct"))
public class ShoppingCartDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long idShoppingCart;
    private Long idProduct;
    private int quantity;
    private Date createdAt;
    private Date updatedAt;
    private String price;
    // Tên và ảnh chốt lúc đặt hàng (giống price); null với giỏ chưa đặt và đơn cũ
    @Column(length = 200)
    private String productName;
    @Lob
    private String image;
    private ShoppingCartDetailStatus status;
}
