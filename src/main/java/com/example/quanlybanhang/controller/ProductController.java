package com.example.quanlybanhang.controller;

import com.example.quanlybanhang.dto.ProductSearchRequest;
import com.example.quanlybanhang.common.ProductFilter;
import com.example.quanlybanhang.common.CommonUtils;
import com.example.quanlybanhang.constant.MessageConstants;
import com.example.quanlybanhang.constant.SalesManagementConstants;
import com.example.quanlybanhang.dto.ProductDTO;
import com.example.quanlybanhang.dto.UpdateProductRequest;
import com.example.quanlybanhang.exception.InvalidException;
import com.example.quanlybanhang.models.Product;
import com.example.quanlybanhang.service.ProductService;
import com.example.quanlybanhang.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final UserService userService;

    /**
     * Admin tạo sản phẩm mới, trả về sản phẩm vừa lưu.
     */
    @PostMapping("/create-product")
    public ResponseEntity<Object> createProduct(@RequestBody Product product, @RequestParam Long idUser) {
        userService.checkRoleAdmin(idUser);
        productService.validateProduct(product);
        productService.save(product);
        return new ResponseEntity<>(product, HttpStatus.CREATED);
    }

    /**
     * Admin ẩn (INACTIVE) hoặc mở bán lại (ACTIVE) sản phẩm.
     */
    @DeleteMapping("/update-status-product")
    public ResponseEntity<Object> updateStatusProduct(@RequestParam String status,
                                                      @RequestParam Long idProduct,
                                                      @RequestParam Long idUser) {

        userService.checkRoleAdmin(idUser);
        if (!SalesManagementConstants.STATUS_ACTIVE.equals(status)
                && !SalesManagementConstants.STATUS_INACTIVE.equals(status)) {
            throw new InvalidException("Trạng thái sản phẩm chỉ nhận ACTIVE hoặc INACTIVE");
        }
        Product product = productService.updateStatus(idProduct, status);
        return new ResponseEntity<>(product, HttpStatus.OK);
    }

    /**
     * Admin sửa thông tin sản phẩm.
     */
    @PutMapping("/update-product")
    public ResponseEntity<Object> updateInformationProduct(@RequestBody UpdateProductRequest productRequest,
                                                           @RequestParam Long idProduct,
                                                           @RequestParam Long idUser) {
        userService.checkRoleAdmin(idUser);
        productService.updateProduct(productRequest, idProduct);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * Admin sửa nhanh giá và số lượng ở bảng quản lý.
     */
    @PutMapping("/update-price-quantity")
    public ResponseEntity<Object> updatePriceAndQuantity(@RequestBody UpdateProductRequest request,
                                                         @RequestParam Long idProduct,
                                                         @RequestParam Long idUser) {
        userService.checkRoleAdmin(idUser);
        productService.updatePriceAndQuantity(request, idProduct);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * Admin xoá sản phẩm (xoá mềm).
     */
    @DeleteMapping("/delete-product")
    public ResponseEntity<Object> deleteProduct(@RequestParam Long idProduct, @RequestParam Long idUser) {
        userService.checkRoleAdmin(idUser);
        productService.softDelete(idProduct);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * Sản phẩm đang bán cho người mua, theo bộ lọc và phân trang.
     */
    @GetMapping("/getAllProduct")
    public ResponseEntity<Object> getAllProductPage(@ModelAttribute ProductSearchRequest request,
                                                    @RequestParam(defaultValue = "0", required = false) int page,
                                                    @RequestParam(defaultValue = "10", required = false) int size)
            throws IOException {
        Pageable pageable = CommonUtils.toPageable(page, size);
        Page<ProductDTO> productDTOPage = productService.getAllProductPage(request, pageable);
        return new ResponseEntity<>(productDTOPage, HttpStatus.OK);
    }

    /**
     * Sản phẩm chưa xoá cho trang quản lý, chỉ dành cho admin.
     */
    @GetMapping("/get-admin-product")
    public ResponseEntity<Object> searchForAdmin(@RequestParam Long idUser,
                                                 @RequestParam(required = false) String productName,
                                                 @RequestParam(defaultValue = "ALL", required = false) ProductFilter filter,
                                                 @RequestParam(defaultValue = "0", required = false) int page,
                                                 @RequestParam(defaultValue = "10", required = false) int size)
            throws IOException {
        userService.checkRoleAdmin(idUser);
        return new ResponseEntity<>(productService.searchForAdmin(productName, filter,
                CommonUtils.toPageable(page, size)), HttpStatus.OK);
    }

    /**
     * Các sản phẩm đã ẩn, chỉ dành cho admin.
     */
    @GetMapping("/get-inactive-product")
    public ResponseEntity<Object> getAllInactiveProduct(@RequestParam Long idUser) throws IOException {
        userService.checkRoleAdmin(idUser);
        return new ResponseEntity<>(productService.getAllInactiveProduct(), HttpStatus.OK);
    }

    /**
     * Chi tiết sản phẩm, kể cả sản phẩm đã ẩn; sản phẩm đã xoá thì báo không tìm thấy.
     */
    @GetMapping("/detailProduct")
    public ResponseEntity<Object> getDetailProduct(@RequestParam Long idProduct) {
        ProductDTO productDTO = new ProductDTO();
        Product product = productService.checkExistProduct(idProduct);
        if (product.isDelete()) {
            throw new InvalidException(MessageConstants.NOT_FOUND_PRODUCT);
        }
        BeanUtils.copyProperties(product, productDTO);
        productDTO.setId(product.getIdProduct());
        productDTO.setImageUrl(CommonUtils.convertToImageUrl(product.getImage()));
        return new ResponseEntity<>(productDTO, HttpStatus.OK);
    }
}
