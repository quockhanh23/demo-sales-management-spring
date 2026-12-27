package com.example.quanlybanhang.controller;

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
        Product product = productService.updateStatus(idProduct, status);
        return new ResponseEntity<>(product, HttpStatus.OK);
    }

    @PutMapping("/update-product")
    public ResponseEntity<Object> updateInformationProduct(@RequestBody UpdateProductRequest productRequest,
                                                           @RequestParam Long idProduct,
                                                           @RequestParam Long idUser) {
        userService.checkRoleAdmin(idUser);
        productService.updateProduct(productRequest, idProduct);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PutMapping("/update-price-quantity")
    public ResponseEntity<Object> updatePriceAndQuantity(@RequestBody UpdateProductRequest request,
                                                         @RequestParam Long idProduct,
                                                         @RequestParam Long idUser) {
        userService.checkRoleAdmin(idUser);
        productService.updatePriceAndQuantity(request, idProduct);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @DeleteMapping("/delete-product")
    public ResponseEntity<Object> deleteProduct(@RequestParam Long idProduct, @RequestParam Long idUser) {
        userService.checkRoleAdmin(idUser);
        productService.softDelete(idProduct);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @GetMapping("/getAllProduct")
    public ResponseEntity<Object> getAllProductPage(@RequestParam(required = false) String productName,
                                                    @RequestParam(defaultValue = "1", required = false) String stock,
                                                    @RequestParam(defaultValue = "0", required = false) int page,
                                                    @RequestParam(defaultValue = "10", required = false) int size)
            throws IOException {
        Pageable pageable = CommonUtils.toPageable(page, size);
        Page<ProductDTO> productDTOPage = productService.getAllProductPage(productName, stock, pageable);
        return new ResponseEntity<>(productDTOPage, HttpStatus.OK);
    }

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

    @GetMapping("/get-inactive-product")
    public ResponseEntity<Object> getAllInactiveProduct(@RequestParam Long idUser) throws IOException {
        userService.checkRoleAdmin(idUser);
        return new ResponseEntity<>(productService.getAllInactiveProduct(), HttpStatus.OK);
    }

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
