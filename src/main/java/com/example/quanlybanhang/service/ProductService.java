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

    /**
     * Tìm sản phẩm theo id, kể cả sản phẩm đã ẩn hoặc đã xoá mềm.
     */
    Optional<Product> findById(Long id);

    /**
     * Lưu sản phẩm, không kiểm tra dữ liệu.
     */
    void save(Product product);

    /**
     * Lưu nhiều sản phẩm, không kiểm tra dữ liệu.
     */
    void saveAll(Iterable<Product> product);

    /**
     * Lấy các sản phẩm theo danh sách id, kể cả sản phẩm đã ẩn hoặc đã xoá mềm; id không tồn tại thì bỏ qua.
     */
    Set<Product> findAllByIdProductIn(List<Long> id);

    /**
     * Lấy và khoá dòng sản phẩm (phải gọi trong transaction) để trừ / hoàn kho an toàn.
     */
    Set<Product> findAllByIdProductInForUpdate(List<Long> id);

    /**
     * Kiểm tra sản phẩm sắp tạo và gán các giá trị mặc định (trạng thái, ngày tạo, ảnh...). Chưa lưu vào DB.
     */
    void validateProduct(Product product);

    /**
     * Lấy sản phẩm theo id, kể cả sản phẩm đã xoá mềm. Không tìm thấy thì báo lỗi.
     */
    Product checkExistProduct(Long idProduct);

    /**
     * Ẩn / mở bán lại sản phẩm (ACTIVE / INACTIVE).
     */
    Product updateStatus(Long idProduct, String status);

    /**
     * Xoá mềm: đánh dấu đã xoá, đơn cũ vẫn xem được.
     */
    void softDelete(Long idProduct);

    /**
     * Sửa thông tin sản phẩm; không gửi danh mục hoặc ảnh thì giữ giá trị cũ.
     */
    void updateProduct(UpdateProductRequest productRequest, Long idProduct);

    /**
     * Sửa nhanh giá và số lượng ở bảng quản lý, các thông tin khác giữ nguyên.
     */
    void updatePriceAndQuantity(UpdateProductRequest request, Long idProduct);

    /**
     * Sản phẩm chưa xoá cho trang quản lý, tìm theo tên và bộ lọc.
     */
    Page<ProductDTO> searchForAdmin(String productName, ProductFilter filter, Pageable pageable) throws IOException;

    /**
     * Sản phẩm đang bán cho người mua, lọc theo tên, danh mục, khoảng giá, còn / hết hàng.
     */
    Page<ProductDTO> getAllProductPage(ProductSearchRequest request, Pageable pageable) throws IOException;

    /**
     * Các sản phẩm đã ẩn (INACTIVE) và chưa xoá.
     */
    List<ProductDTO> getAllInactiveProduct() throws IOException;
}
