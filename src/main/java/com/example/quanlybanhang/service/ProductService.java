package com.example.quanlybanhang.service;

import com.example.quanlybanhang.dto.ProductSearchRequest;
import com.example.quanlybanhang.common.ProductFilter;
import com.example.quanlybanhang.dto.ProductDTO;
import com.example.quanlybanhang.dto.UpdateProductRequest;
import com.example.quanlybanhang.models.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface ProductService {

    Optional<Product> findById(Long id);

    void save(Product product);

    void saveAll(Iterable<Product> product);

    Set<Product> findAllByIdProductIn(List<Long> id);

    /**
     * Lấy và khoá dòng sản phẩm (phải gọi trong transaction) để trừ / hoàn kho an toàn.
     */
    Set<Product> findAllByIdProductInForUpdate(List<Long> id);

    void validateProduct(Product product);

    Product checkExistProduct(Long idProduct);

    /**
     * Ẩn / mở bán lại sản phẩm (ACTIVE / INACTIVE).
     */
    Product updateStatus(Long idProduct, String status);

    /**
     * Xoá mềm: đánh dấu đã xoá, đơn cũ vẫn xem được.
     */
    void softDelete(Long idProduct);

    void updateProduct(UpdateProductRequest productRequest, Long idProduct);

    /**
     * Sửa nhanh giá và số lượng ở bảng quản lý, các thông tin khác giữ nguyên.
     */
    void updatePriceAndQuantity(UpdateProductRequest request, Long idProduct);

    Page<ProductDTO> searchForAdmin(String productName, ProductFilter filter, Pageable pageable) throws IOException;

    Page<ProductDTO> getAllProductPage(ProductSearchRequest request, Pageable pageable) throws IOException;

    List<ProductDTO> getAllInactiveProduct() throws IOException;
}
