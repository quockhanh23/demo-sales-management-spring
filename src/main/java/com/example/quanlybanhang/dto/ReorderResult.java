package com.example.quanlybanhang.dto;

import java.util.List;

/**
 * Kết quả thêm lại sản phẩm của đơn cũ vào giỏ.
 *
 * @param addedProducts       số loại sản phẩm đã thêm (kể cả loại chỉ thêm được một phần)
 * @param reducedProducts     tên các sản phẩm không đủ hàng nên chỉ thêm được một phần
 * @param unavailableProducts tên các sản phẩm đã ngừng bán, hết hàng, hoặc giỏ đã có đủ số còn lại
 */
public record ReorderResult(int addedProducts, List<String> reducedProducts, List<String> unavailableProducts) {
}
