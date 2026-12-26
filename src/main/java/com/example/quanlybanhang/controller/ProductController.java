package com.example.quanlybanhang.controller;

import com.example.quanlybanhang.common.CommonUtils;
import com.example.quanlybanhang.constant.MessageConstants;
import com.example.quanlybanhang.constant.SalesManagementConstants;
import com.example.quanlybanhang.dto.ProductDTO;
import com.example.quanlybanhang.exeption.InvalidException;
import com.example.quanlybanhang.models.Product;
import com.example.quanlybanhang.service.ProductService;
import com.example.quanlybanhang.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.Date;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final UserService userService;

    @PostMapping("/create-product")
    public ResponseEntity<Object> createProduct(@RequestBody Product product, @RequestParam Long idUser) {
        userService.checkRoleAdmin(idUser);
        productService.validateProduct(product);
        productService.save(product);
        return new ResponseEntity<>(product, HttpStatus.CREATED);
    }

    @DeleteMapping("/update-status-product")
    public ResponseEntity<Object> updateStatusProduct(@RequestParam String status,
                                                      @RequestParam Long idProduct,
                                                      @RequestParam Long idUser) {

        userService.checkRoleAdmin(idUser);
        if (!SalesManagementConstants.STATUS_ACTIVE.equals(status)
                && !SalesManagementConstants.STATUS_INACTIVE.equals(status)) {
            throw new InvalidException("Trạng thái sản phẩm chỉ nhận ACTIVE hoặc INACTIVE");
        }
        Product product = productService.checkExistProduct(idProduct);
        product.setStatus(status);
        product.setUpdatedAt(new Date());
        productService.save(product);
        return new ResponseEntity<>(product, HttpStatus.OK);
    }

    @PutMapping("/update-product")
    public ResponseEntity<Object> updateInformationProduct(@RequestBody Product productRequest,
                                                           @RequestParam Long idProduct,
                                                           @RequestParam Long idUser) {
        userService.checkRoleAdmin(idUser);
        productService.updateProduct(productRequest, idProduct);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @DeleteMapping("/delete-product")
    public ResponseEntity<Object> deleteProduct(@RequestParam Long idProduct, @RequestParam Long idUser) {
        userService.checkRoleAdmin(idUser);
        Product product = productService.checkExistProduct(idProduct);
        product.setDelete(true);
        productService.save(product);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @GetMapping("/getAllProduct")
    public ResponseEntity<Object> getAllProductPage(@RequestParam(required = false) String productName,
                                                    @RequestParam(defaultValue = "1", required = false) String stock,
                                                    @RequestParam(defaultValue = "0", required = false) int page,
                                                    @RequestParam(defaultValue = "10", required = false) int size)
            throws IOException {
        if (page < 0 || size <= 0 || size > 100) {
            throw new InvalidException("Tham số phân trang không hợp lệ");
        }
        Pageable pageable = PageRequest.of(page, size);
        Page<ProductDTO> productDTOPage = productService.getAllProductPage(productName, stock, pageable);
        return new ResponseEntity<>(productDTOPage, HttpStatus.OK);
    }

    @GetMapping("/get-inactive-product")
    public ResponseEntity<Object> getAllInactiveProduct(@RequestParam Long idUser) throws IOException {
        userService.checkRoleAdmin(idUser);
        return new ResponseEntity<>(productService.getAllInactiveProduct(), HttpStatus.OK);
    }

    @GetMapping("/detailProduct")
    public ResponseEntity<Object> getDetailProduct(@RequestParam Long idProduct) throws IOException {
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
