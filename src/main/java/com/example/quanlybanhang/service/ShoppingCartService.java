package com.example.quanlybanhang.service;

import com.example.quanlybanhang.dto.ReorderResult;
import com.example.quanlybanhang.dto.ProductDTO;
import com.example.quanlybanhang.dto.ShoppingCartDTO;
import com.example.quanlybanhang.models.ShoppingCart;

import java.io.IOException;
import java.util.Optional;

public interface ShoppingCartService {

    Optional<ShoppingCart> findById(Long id);

    ShoppingCart checkExistOrderProduct(Long idOrder);

    long countAllByUser(Long idUser);

    void addToCart(Long idUser, ProductDTO productDTO);

    /**
     * Mua lại: thêm các sản phẩm của đơn cũ vào giỏ hiện tại, theo giá và tồn kho hiện tại.
     */
    ReorderResult reorder(Long idUser, Long idShoppingCart);

    void removeToCart(Long idUser, Long idProduct);

    void decreaseProduct(Long idUser, Long idProduct);

    void increaseProduct(Long idUser, Long idProduct);

    ShoppingCartDTO getAllProductInCart(Long idUser) throws IOException;

    ShoppingCartDTO getAllProductInOrder(Long idShoppingCart) throws IOException;

    /**
     * Thanh toán giỏ hàng để tạo đơn: nếu giỏ còn PENDING thì trừ kho, chốt giá, chuyển sang BOUGHT.
     * Trả về tổng tiền tính theo giá đã chốt.
     */
    String checkoutForOrder(Long idShoppingCart, Long idUser);

    /**
     * Hoàn lại tồn kho cho các sản phẩm trong giỏ đã thanh toán (dùng khi huỷ / trả đơn).
     */
    void restoreStock(Long idShoppingCart);
}
