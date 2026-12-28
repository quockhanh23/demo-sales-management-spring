package com.example.quanlybanhang.controller;


import com.example.quanlybanhang.dto.StarCount;
import com.example.quanlybanhang.models.ProductRating;
import com.example.quanlybanhang.service.ProductRatingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stars")
@RequiredArgsConstructor
public class ProductRatingController {

    private final ProductRatingService productRatingService;

    /**
     * Số lượt đánh giá của sản phẩm theo từng mức sao.
     */
    @GetMapping("/get-star-count")
    public ResponseEntity<Object> countStarByProduct(@RequestParam Long idProduct) {
        List<StarCount> list = productRatingService.countByStar(idProduct);
        return new ResponseEntity<>(list, HttpStatus.OK);
    }

    /**
     * Đánh giá của user cho sản phẩm; chưa đánh giá thì body rỗng.
     */
    @GetMapping("/get-star-by-user")
    public ResponseEntity<Object> getAllStarByUserAndProduct(@RequestParam Long idUser,
                                                             @RequestParam Long idProduct) {
        ProductRating productRating = productRatingService.findStarByUserAndProduct(idUser, idProduct);
        return new ResponseEntity<>(productRating, HttpStatus.OK);
    }

    /**
     * Đánh giá sản phẩm đã nhận hàng, type: số sao từ 1 đến 5. Đánh giá lại thì cập nhật số sao.
     */
    @PostMapping("/create-star")
    public ResponseEntity<Object> create(@RequestParam Long idProduct,
                                         @RequestParam Long idUser,
                                         @RequestParam String type) {
        productRatingService.rateProduct(idUser, idProduct, type);
        return new ResponseEntity<>(HttpStatus.OK);
    }
}
