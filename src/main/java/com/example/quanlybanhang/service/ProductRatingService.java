package com.example.quanlybanhang.service;

import com.example.quanlybanhang.dto.StarCount;
import com.example.quanlybanhang.models.ProductRating;

import java.util.List;

public interface ProductRatingService {

    /**
     * Số lượt đánh giá theo từng mức sao; mức chưa ai đánh giá thì không có trong danh sách.
     */
    List<StarCount> countByStar(Long idProduct);

    /**
     * Tạo mới hoặc cập nhật đánh giá của user cho sản phẩm, đã lưu vào DB.
     */
    void rateProduct(Long idUser, Long idProduct, String type);

    /**
     * Đánh giá của user cho sản phẩm; chưa đánh giá thì trả về null.
     */
    ProductRating findStarByUserAndProduct(Long idUser, Long idProduct);
}
