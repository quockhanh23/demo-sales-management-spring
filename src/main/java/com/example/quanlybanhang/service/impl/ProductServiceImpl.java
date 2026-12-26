package com.example.quanlybanhang.service.impl;

import com.example.quanlybanhang.common.CommonUtils;
import com.example.quanlybanhang.constant.CommonConstant;
import com.example.quanlybanhang.constant.MessageConstants;
import com.example.quanlybanhang.constant.SalesManagementConstants;
import com.example.quanlybanhang.constant.UploadFileConstant;
import com.example.quanlybanhang.dto.ProductDTO;
import com.example.quanlybanhang.dto.UpdateProductRequest;
import com.example.quanlybanhang.exeption.InvalidException;
import com.example.quanlybanhang.models.Product;
import com.example.quanlybanhang.repository.CategoryRepository;
import com.example.quanlybanhang.repository.ProductRepository;
import com.example.quanlybanhang.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    @Override
    public Optional<Product> findById(Long id) {
        return productRepository.findById(id);
    }

    @Override
    public void save(Product product) {
        productRepository.save(product);
    }

    @Override
    public void saveAll(Iterable<Product> product) {
        productRepository.saveAll(product);
    }

    @Override
    public void delete(Long id) {
        productRepository.deleteById(id);
    }

    @Override
    public Set<Product> findAllByIdProductIn(List<Long> id) {
        return productRepository.findAllByIdProductIn(id);
    }

    @Override
    public Set<Product> findAllByIdProductInForUpdate(List<Long> id) {
        return productRepository.findAllByIdProductInForUpdate(id);
    }

    @Override
    public void validateProduct(Product product) {
        validateProductFields(product.getProductName(), product.getPrice(), product.getDescription());
        validateCategory(product.getIdCategory());
        if (product.getQuantity() <= 0) {
            throw new InvalidException(MessageConstants.PRODUCT_QUANTITY_MUST_GREAT_THAN_ZERO);
        }
        if (StringUtils.isEmpty(product.getImage())) {
            product.setImage(UploadFileConstant.SRC_IMAGE_PROJECT + SalesManagementConstants.DEFAULT_NO_IMAGE);
        }
        // Tạo mới: không cho client ghi đè sản phẩm có sẵn qua idProduct, hay tạo sẵn sản phẩm đã xoá
        product.setIdProduct(null);
        product.setDelete(false);
        product.setUpdatedAt(null);
        product.setPrice(product.getPrice().trim());
        product.setOutOfStock(false);
        product.setStatus(SalesManagementConstants.STATUS_ACTIVE);
        product.setCreatedAt(new Date());
    }

    private void validateProductFields(String productName, String price, String description) {
        if (StringUtils.isBlank(productName)) {
            throw new InvalidException(MessageConstants.PRODUCT_NAME_NOT_EMPTY);
        }
        if (productName.length() > 200) {
            throw new InvalidException("Tên sản phẩm không quá 200 kí tự");
        }
        if (StringUtils.isBlank(price)) {
            throw new InvalidException(MessageConstants.PRODUCT_PRICE_NOT_EMPTY);
        }
        try {
            if (new BigDecimal(price.trim()).signum() < 0) {
                throw new InvalidException(MessageConstants.PRODUCT_PRICE_INVALID);
            }
        } catch (NumberFormatException e) {
            throw new InvalidException(MessageConstants.PRODUCT_PRICE_INVALID);
        }
        if (StringUtils.isNotEmpty(description) && description.length() > 500) {
            throw new InvalidException(MessageConstants.PRODUCT_DESCRIPTION_MAX_SIZE);
        }
    }

    /**
     * Danh mục (nếu có truyền) phải tồn tại.
     */
    private void validateCategory(Long idCategory) {
        if (Objects.nonNull(idCategory) && !categoryRepository.existsById(idCategory)) {
            throw new InvalidException(MessageConstants.NOT_FOUND_CATEGORY);
        }
    }

    public Product checkExistProduct(Long idProduct) {
        Optional<Product> product = findById(idProduct);
        if (product.isEmpty()) {
            throw new InvalidException(MessageConstants.NOT_FOUND_PRODUCT);
        } else {
            return product.get();
        }
    }

    /**
     * Khoá dòng sản phẩm (giống lúc đặt hàng trừ kho) để không ghi đè số lượng
     * khi có đơn hàng đang trừ kho cùng lúc. Phải gọi trong transaction.
     */
    private Product lockProduct(Long idProduct) {
        return productRepository.findAllByIdProductInForUpdate(List.of(idProduct))
                .stream().findFirst()
                .orElseThrow(() -> new InvalidException(MessageConstants.NOT_FOUND_PRODUCT));
    }

    @Override
    @Transactional
    public Product updateStatus(Long idProduct, String status) {
        Product product = lockProduct(idProduct);
        product.setStatus(status);
        product.setUpdatedAt(new Date());
        return productRepository.save(product);
    }

    @Override
    @Transactional
    public void softDelete(Long idProduct) {
        Product product = lockProduct(idProduct);
        product.setDelete(true);
        product.setUpdatedAt(new Date());
        productRepository.save(product);
    }

    @Override
    @Transactional
    public void updateProduct(UpdateProductRequest productRequest, Long idProduct) {
        Product product = lockProduct(idProduct);
        validateProductFields(productRequest.getProductName(), productRequest.getPrice(),
                productRequest.getDescription());
        if (Objects.isNull(productRequest.getQuantity())) {
            throw new InvalidException(MessageConstants.PRODUCT_QUANTITY_NOT_EMPTY);
        }
        if (productRequest.getQuantity() < 0) {
            throw new InvalidException(MessageConstants.PRODUCT_QUANTITY_MUST_NOT_NEGATIVE);
        }
        // Không gửi idCategory thì giữ danh mục cũ
        if (Objects.nonNull(productRequest.getIdCategory())) {
            validateCategory(productRequest.getIdCategory());
            product.setIdCategory(productRequest.getIdCategory());
        }
        // Không gửi ảnh mới thì giữ ảnh cũ
        if (StringUtils.isNotBlank(productRequest.getImage())) {
            product.setImage(productRequest.getImage());
        }
        product.setProductName(productRequest.getProductName());
        product.setDescription(productRequest.getDescription());
        product.setQuantity(resolveNewQuantity(productRequest, product.getQuantity()));
        product.setOutOfStock(product.getQuantity() <= 0);
        product.setPrice(productRequest.getPrice().trim());
        product.setUpdatedAt(new Date());
        productRepository.save(product);
    }

    /**
     * Admin không đổi số lượng thì giữ tồn kho hiện tại (có thể đã giảm do có đơn trong lúc mở form).
     * Có đổi mà tồn kho đã khác lúc mở form thì báo lỗi, không ghi đè.
     */
    private int resolveNewQuantity(UpdateProductRequest request, int currentQuantity) {
        Integer originalQuantity = request.getOriginalQuantity();
        if (Objects.isNull(originalQuantity)) return request.getQuantity();
        if (originalQuantity.equals(request.getQuantity())) return currentQuantity;
        if (originalQuantity != currentQuantity) {
            throw new InvalidException("Tồn kho vừa thay đổi (hiện còn " + currentQuantity
                    + "), vui lòng tải lại trang rồi sửa số lượng");
        }
        return request.getQuantity();
    }

    @Override
    public Page<ProductDTO> getAllProductPage(String productName, String stock, Pageable pageable) throws IOException {
        if (!CommonConstant.IN_STOCK.equals(stock) && !CommonConstant.OUT_STOCK.equals(stock)) {
            throw new InvalidException("Tham số stock chỉ nhận 1 (còn hàng) hoặc 0 (hết hàng)");
        }
        Page<Product> page;
        String keyword = escapeLike(productName);
        if (StringUtils.isEmpty(productName)) {
            page = CommonConstant.IN_STOCK.equals(stock)
                    ? productRepository.getAllProductPage(pageable)
                    : productRepository.getAllProductPageOutStock(pageable);
        } else {
            page = CommonConstant.IN_STOCK.equals(stock)
                    ? productRepository.getAllSearchProductPage(keyword, pageable)
                    : productRepository.getAllSearchProductPageOutStock(keyword, pageable);
        }
        List<Product> productList = page.getContent();
        List<ProductDTO> productDTOList = convertToProductDTO(productList);
        return new PageImpl<>(productDTOList, pageable, page.getTotalElements());
    }

    @Override
    public List<ProductDTO> getAllInactiveProduct() throws IOException {
        return convertToProductDTO(productRepository.getAllInactiveProduct());
    }

    /**
     * Ký tự %, _ và \ trong từ khoá phải được tìm đúng nghĩa đen, không phải ký tự đại diện của LIKE.
     */
    private String escapeLike(String keyword) {
        if (keyword == null) return null;
        return keyword.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private List<ProductDTO> convertToProductDTO(List<Product> productList) throws IOException {
        List<ProductDTO> productDTOS = new ArrayList<>();
        if (!CollectionUtils.isEmpty(productList)) {
            for (Product product : productList) {
                ProductDTO productDTO = new ProductDTO();
                productDTO.setImageUrl(CommonUtils.convertToImageUrl(product.getImage()));
                productDTO.setId(product.getIdProduct());
                productDTO.setProductName(product.getProductName());
                productDTO.setPrice(product.getPrice());
                productDTO.setQuantity(product.getQuantity());
                productDTO.setOutOfStock(product.isOutOfStock());
                productDTOS.add(productDTO);
            }
        }
        return productDTOS;
    }
}
