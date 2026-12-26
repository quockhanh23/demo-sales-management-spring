package com.example.quanlybanhang.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateProductRequest {
    private String productName;
    private Long idCategory;
    private String price;
    private String image;
    private String description;
    /**
     * Integer (không phải int) để phân biệt bỏ trống với 0.
     */
    private Integer quantity;
    /**
     * Số lượng admin nhìn thấy lúc mở form, dùng để phát hiện tồn kho đã thay đổi trong lúc sửa.
     */
    private Integer originalQuantity;
}
