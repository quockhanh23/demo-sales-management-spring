package com.example.quanlybanhang.dto;

import com.example.quanlybanhang.common.ProductSort;
import com.example.quanlybanhang.constant.CommonConstant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Bộ lọc danh sách sản phẩm của khách (query params); trường nào bỏ trống thì không lọc theo trường đó */
@Getter
@Setter
@NoArgsConstructor
public class ProductSearchRequest {
    private String productName;
    /** 1: còn hàng, 0: hết hàng */
    private String stock = CommonConstant.IN_STOCK;
    private Long idCategory;
    /** Khoảng giá, tính cả 2 đầu */
    private Long minPrice;
    private Long maxPrice;
    private ProductSort sort = ProductSort.NEWEST;
}
