package com.example.quanlybanhang.controller;

import com.example.quanlybanhang.dto.ProductDTO;
import com.example.quanlybanhang.dto.ShoppingCartDTO;
import com.example.quanlybanhang.service.ShoppingCartService;
import com.example.quanlybanhang.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class ShoppingCartController {

    private final ShoppingCartService shoppingCartService;
    private final UserService userService;

    /**
     * Thêm 1 đơn vị sản phẩm vào giỏ, chỉ dùng id trong productDTO.
     */
    @PostMapping("/add-to-cart")
    public ResponseEntity<Object> addToCart(@RequestParam Long idUser,
                                            @RequestBody ProductDTO productDTO) {
        shoppingCartService.addToCart(idUser, productDTO);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * Mua lại đơn cũ, trả về số sản phẩm đã thêm và các sản phẩm bị giảm số lượng hoặc không còn bán.
     */
    @PostMapping("/reorder")
    public ResponseEntity<Object> reorder(@RequestParam Long idUser, @RequestParam Long idShoppingCart) {
        return new ResponseEntity<>(shoppingCartService.reorder(idUser, idShoppingCart), HttpStatus.OK);
    }

    /**
     * Bỏ hẳn sản phẩm khỏi giỏ.
     */
    @DeleteMapping("/remove-from-cart")
    public ResponseEntity<Object> removeFromCart(@RequestParam Long idUser,
                                                 @RequestParam Long idProduct) {
        shoppingCartService.removeToCart(idUser, idProduct);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * Giảm 1 đơn vị sản phẩm trong giỏ.
     */
    @PutMapping("/decrease-product")
    public ResponseEntity<Object> decreaseProduct(@RequestParam Long idUser,
                                                  @RequestParam Long idProduct) {
        shoppingCartService.decreaseProduct(idUser, idProduct);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * Tăng 1 đơn vị sản phẩm trong giỏ.
     */
    @PutMapping("/increase-product")
    public ResponseEntity<Object> increaseProduct(@RequestParam Long idUser,
                                                  @RequestParam Long idProduct) {
        shoppingCartService.increaseProduct(idUser, idProduct);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * Nội dung giỏ hiện tại của user.
     */
    @GetMapping("/all-in-cart")
    public ResponseEntity<Object> getAllProductInCart(@RequestParam Long idUser) throws IOException {
        ShoppingCartDTO shoppingCartDTO = shoppingCartService.getAllProductInCart(idUser);
        return new ResponseEntity<>(shoppingCartDTO, HttpStatus.OK);
    }

    /**
     * Nội dung một giỏ / đơn theo id, chỉ chủ giỏ hoặc admin được xem.
     */
    @GetMapping("/get-detail-shopping-cart")
    public ResponseEntity<Object> getDetailShoppingCartById(@RequestParam Long idShoppingCart,
                                                            @RequestParam Long idUser) throws IOException {
        userService.checkOwnerOrAdmin(idUser, shoppingCartService.checkExistOrderProduct(idShoppingCart).getIdUser());
        ShoppingCartDTO shoppingCartDTO = shoppingCartService.getAllProductInOrder(idShoppingCart);
        return new ResponseEntity<>(shoppingCartDTO, HttpStatus.OK);
    }

    /**
     * Số sản phẩm khác nhau trong giỏ, dùng cho số trên biểu tượng giỏ hàng.
     */
    @GetMapping("/count-order")
    public ResponseEntity<Object> countOrder(@RequestParam Long idUser) {
        long count = shoppingCartService.countAllByUser(idUser);
        return new ResponseEntity<>(count, HttpStatus.OK);
    }
}
