package com.example.quanlybanhang.repository;

import com.example.quanlybanhang.models.ShoppingCartDetail;
import com.example.quanlybanhang.common.ShoppingCartDetailStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ShoppingCartDetailRepository extends JpaRepository<ShoppingCartDetail, Long> {

    /**
     * Số sản phẩm khác nhau đang có trong giỏ (dùng cho số trên biểu tượng giỏ hàng).
     */
    @Query("select count(distinct d.idProduct) from ShoppingCartDetail d " +
            "where d.idShoppingCart = :idShoppingCart and d.status = :status")
    long countProductInCart(@Param("idShoppingCart") Long idShoppingCart,
                            @Param("status") ShoppingCartDetailStatus status);
}
