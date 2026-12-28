package com.example.quanlybanhang.service;

import com.example.quanlybanhang.dto.ReorderResult;
import com.example.quanlybanhang.dto.ProductDTO;
import com.example.quanlybanhang.dto.ShoppingCartDTO;
import com.example.quanlybanhang.models.ShoppingCart;

import java.io.IOException;
import java.util.Optional;

public interface ShoppingCartService {

    /**
     * Tìm giỏ hàng theo id, kể cả giỏ đã đặt.
     */
    Optional<ShoppingCart> findById(Long id);

    /**
     * Lấy giỏ hàng theo id. Không tìm thấy thì báo lỗi.
     */
    ShoppingCart checkExistOrderProduct(Long idOrder);

    /**
     * Số sản phẩm khác nhau trong giỏ hiện tại của user; chưa có giỏ thì trả về 0.
     */
    long countAllByUser(Long idUser);

    /**
     * Thêm 1 đơn vị sản phẩm (theo productDTO.id) vào giỏ, tạo giỏ mới nếu user chưa có.
     */
    void addToCart(Long idUser, ProductDTO productDTO);

    /**
     * Mua lại: thêm các sản phẩm của đơn cũ vào giỏ hiện tại, theo giá và tồn kho hiện tại.
     */
    ReorderResult reorder(Long idUser, Long idShoppingCart);

    /**
     * Bỏ hẳn sản phẩm khỏi giỏ, không kể số lượng.
     */
    void removeToCart(Long idUser, Long idProduct);

    /**
     * Giảm 1 đơn vị sản phẩm trong giỏ; chỉ còn 1 thì bỏ sản phẩm khỏi giỏ.
     */
    void decreaseProduct(Long idUser, Long idProduct);

    /**
     * Tăng 1 đơn vị sản phẩm trong giỏ, không vượt quá tồn kho.
     */
    void increaseProduct(Long idUser, Long idProduct);

    /**
     * Nội dung giỏ hiện tại của user, tính theo giá hiện tại; chưa có giỏ thì trả về DTO rỗng.
     */
    ShoppingCartDTO getAllProductInCart(Long idUser) throws IOException;

    /**
     * Nội dung một giỏ theo id; giỏ đã đặt thì dùng giá, tên và ảnh đã chốt lúc đặt.
     */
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
