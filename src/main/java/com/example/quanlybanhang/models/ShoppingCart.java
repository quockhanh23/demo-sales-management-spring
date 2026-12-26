package com.example.quanlybanhang.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(indexes = @Index(columnList = "idUser, status"))
public class ShoppingCart {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long idUser;
    private Date createdAt;
    private Date updatedAt;
    @Column(length = 20)
    private String status;

    // Liên kết qua cột id_shopping_cart của ShoppingCartDetail (cột này do ShoppingCartDetail.idShoppingCart ghi).
    // orphanRemoval: bỏ 1 dòng khỏi danh sách thì dòng đó bị xoá khỏi DB.
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "idShoppingCart", insertable = false, updatable = false)
    private List<ShoppingCartDetail> productDetails;
}
