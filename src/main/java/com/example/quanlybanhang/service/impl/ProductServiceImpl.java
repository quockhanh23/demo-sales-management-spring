package com.example.quanlybanhang.service.impl;

import com.example.quanlybanhang.common.ProductSort;
import com.example.quanlybanhang.dto.ProductSearchRequest;
import com.example.quanlybanhang.common.ProductFilter;
import com.example.quanlybanhang.common.CommonUtils;
import com.example.quanlybanhang.constant.CommonConstant;
import com.example.quanlybanhang.constant.MessageConstants;
import com.example.quanlybanhang.constant.SalesManagementConstants;
import com.example.quanlybanhang.dto.ProductDTO;
import com.example.quanlybanhang.dto.UpdateProductRequest;
import com.example.quanlybanhang.exception.InvalidException;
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
            product.setImage(SalesManagementConstants.DEFAULT_NO_IMAGE);
        }
        // Tạo mới: không cho client ghi đè sản phẩm có sẵn qua idProduct, hay tạo sẵn sản phẩm đã xoá
        product.setIdProduct(null);
        product.setDelete(false);
        product.setUpdatedAt(null);
        product.setProductName(product.getProductName().trim());
        product.setPrice(product.getPrice().trim());
        product.setOutOfStock(false);
        product.setStatus(SalesManagementConstants.STATUS_ACTIVE);
        product.setCreatedAt(new Date());
    }

    /**
     * Kiểm tra tên, giá và mô tả; dùng chung cho tạo mới và sửa sản phẩm.
     */
    private void validateProductFields(String productName, String price, String description) {
        if (StringUtils.isBlank(productName)) {
            throw new InvalidException(MessageConstants.PRODUCT_NAME_NOT_EMPTY);
        }
        if (productName.trim().length() > 200) {
            throw new InvalidException("Tên sản phẩm không quá 200 kí tự");
        }
        validatePrice(price);
        if (StringUtils.isNotEmpty(description) && description.length() > 500) {
            throw new InvalidException(MessageConstants.PRODUCT_DESCRIPTION_MAX_SIZE);
        }
    }

    /**
     * Giá phải là số nguyên không âm, tối đa 12 chữ số.
     */
    private void validatePrice(String price) {
        if (StringUtils.isBlank(price)) {
            throw new InvalidException(MessageConstants.PRODUCT_PRICE_NOT_EMPTY);
        }
        // Giá VNĐ: số nguyên, tối đa 12 chữ số (không nhận dạng 1e300 làm tổng tiền đơn hàng vượt độ dài cột)
        if (!price.trim().matches("[0-9]{1,12}")) {
            throw new InvalidException(MessageConstants.PRODUCT_PRICE_INVALID);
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
     * Sản phẩm đã xoá (ví dụ ở tab khác) coi như không tồn tại.
     */
    private Product lockProduct(Long idProduct) {
        return productRepository.findAllByIdProductInForUpdate(List.of(idProduct))
                .stream().filter(product -> !product.isDelete()).findFirst()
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
        // Không gửi idCategory thì giữ danh mục cũ
        if (Objects.nonNull(productRequest.getIdCategory())) {
            validateCategory(productRequest.getIdCategory());
            product.setIdCategory(productRequest.getIdCategory());
        }
        // Không gửi ảnh mới thì giữ ảnh cũ
        if (StringUtils.isNotBlank(productRequest.getImage())) {
            product.setImage(productRequest.getImage());
        }
        product.setProductName(productRequest.getProductName().trim());
        product.setDescription(productRequest.getDescription());
        applyPriceAndQuantity(product, productRequest);
        productRepository.save(product);
    }

    @Override
    @Transactional
    public void updatePriceAndQuantity(UpdateProductRequest request, Long idProduct) {
        Product product = lockProduct(idProduct);
        validatePrice(request.getPrice());
        applyPriceAndQuantity(product, request);
        productRepository.save(product);
    }

    /** Giá phải được kiểm tra trước khi gọi */
    private void applyPriceAndQuantity(Product product, UpdateProductRequest request) {
        if (Objects.isNull(request.getQuantity())) {
            throw new InvalidException(MessageConstants.PRODUCT_QUANTITY_NOT_EMPTY);
        }
        if (request.getQuantity() < 0) {
            throw new InvalidException(MessageConstants.PRODUCT_QUANTITY_MUST_NOT_NEGATIVE);
        }
        product.setQuantity(resolveNewQuantity(request, product.getQuantity()));
        product.setOutOfStock(product.getQuantity() <= 0);
        product.setPrice(request.getPrice().trim());
        product.setUpdatedAt(new Date());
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
    public Page<ProductDTO> searchForAdmin(String productName, ProductFilter filter, Pageable pageable)
            throws IOException {
        String status = switch (filter) {
            case ALL -> null;
            case HIDDEN -> SalesManagementConstants.STATUS_INACTIVE;
            default -> SalesManagementConstants.STATUS_ACTIVE;
        };
        int minQuantity = filter == ProductFilter.LOW_STOCK ? 1 : Integer.MIN_VALUE;
        int maxQuantity = switch (filter) {
            case LOW_STOCK -> ProductFilter.LOW_STOCK_MAX;
            case OUT_OF_STOCK -> 0;
            default -> Integer.MAX_VALUE;
        };
        Page<Product> page = productRepository.searchForAdmin(
                CommonUtils.toLikeKeyword(productName), status, minQuantity, maxQuantity, pageable);
        return new PageImpl<>(convertToProductDTO(page.getContent()), pageable, page.getTotalElements());
    }

    @Override
    public Page<ProductDTO> getAllProductPage(ProductSearchRequest request, Pageable pageable) throws IOException {
        String stock = request.getStock();
        if (!CommonConstant.IN_STOCK.equals(stock) && !CommonConstant.OUT_STOCK.equals(stock)) {
            throw new InvalidException("Tham số stock chỉ nhận 1 (còn hàng) hoặc 0 (hết hàng)");
        }
        if (request.getMinPrice() != null && request.getMaxPrice() != null
                && request.getMinPrice() > request.getMaxPrice()) {
            throw new InvalidException("Giá từ không được lớn hơn giá đến");
        }
        // Bỏ dấu cách thừa ở đầu / cuối từ khoá (bàn phím điện thoại hay tự thêm)
        String keyword = escapeLike(StringUtils.trimToEmpty(request.getProductName()));
        ProductSort sort = Objects.requireNonNullElse(request.getSort(), ProductSort.NEWEST);
        Page<Product> page = productRepository.search(keyword, CommonConstant.IN_STOCK.equals(stock),
                request.getIdCategory(), request.getMinPrice(), request.getMaxPrice(), sort.name(), pageable);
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
        return keyword.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    /**
     * Đổi danh sách sản phẩm sang DTO, kèm đường dẫn web của ảnh.
     */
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
                productDTO.setStatus(product.getStatus());
                productDTOS.add(productDTO);
            }
        }
        return productDTOS;
    }
}
