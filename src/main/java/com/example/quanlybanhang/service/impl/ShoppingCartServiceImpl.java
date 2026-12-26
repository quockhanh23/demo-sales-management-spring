package com.example.quanlybanhang.service.impl;

import com.example.quanlybanhang.common.CommonUtils;
import com.example.quanlybanhang.common.ShoppingCartDetailStatus;
import com.example.quanlybanhang.constant.MessageConstants;
import com.example.quanlybanhang.constant.SalesManagementConstants;
import com.example.quanlybanhang.dto.ProductDTO;
import com.example.quanlybanhang.dto.ShoppingCartDTO;
import com.example.quanlybanhang.dto.ShoppingCartDetailDTO;
import com.example.quanlybanhang.exception.InvalidException;
import com.example.quanlybanhang.models.Product;
import com.example.quanlybanhang.models.ShoppingCart;
import com.example.quanlybanhang.models.ShoppingCartDetail;
import com.example.quanlybanhang.models.User;
import com.example.quanlybanhang.repository.ShoppingCartDetailRepository;
import com.example.quanlybanhang.repository.ShoppingCartRepository;
import com.example.quanlybanhang.service.ProductService;
import com.example.quanlybanhang.service.ShoppingCartService;
import com.example.quanlybanhang.service.UserService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ShoppingCartServiceImpl implements ShoppingCartService {

    private final UserService userService;
    private final ProductService productService;
    private final ShoppingCartRepository shoppingCartRepository;
    private final ShoppingCartDetailRepository shoppingCartDetailRepository;

    @Override
    public Optional<ShoppingCart> findById(Long id) {
        return shoppingCartRepository.findById(id);
    }

    @Override
    public ShoppingCart checkExistOrderProduct(Long idOrder) {
        Optional<ShoppingCart> optionalOrderProduct = findById(idOrder);
        if (optionalOrderProduct.isEmpty()) {
            throw new InvalidException(MessageConstants.NOT_FOUND_ORDER);
        }
        return optionalOrderProduct.get();
    }

    @Override
    public long countAllByUser(Long idUser) {
        ShoppingCart shoppingCart = checkOrderProduct(idUser);
        if (Objects.isNull(shoppingCart)) return 0;
        // Đếm bằng 1 câu SQL, không tải cả giỏ hàng lên
        return shoppingCartDetailRepository.countProductInCart(shoppingCart.getId(), ShoppingCartDetailStatus.IN_CART);
    }

    @Override
    @Transactional
    public void addToCart(Long idUser, ProductDTO productDTO) {
        userService.lockActiveUser(idUser);
        if (Objects.isNull(productDTO) || Objects.isNull(productDTO.getId())) {
            throw new InvalidException(MessageConstants.NOT_FOUND_PRODUCT);
        }
        ShoppingCart shoppingCart = checkOrderProduct(idUser);
        if (Objects.isNull(shoppingCart)) {
            shoppingCart = new ShoppingCart();
            shoppingCart.setCreatedAt(new Date());
            shoppingCart.setIdUser(idUser);
            shoppingCart.setStatus(SalesManagementConstants.STATUS_ORDER_PENDING);
            shoppingCart.setProductDetails(new ArrayList<>());
            shoppingCart = shoppingCartRepository.save(shoppingCart);
        }
        addOneProductToCart(shoppingCart, productDTO.getId());
    }

    /**
     * Thêm 1 sản phẩm vào giỏ, kiểm tra sản phẩm còn bán và không vượt quá tồn kho.
     */
    private void addOneProductToCart(ShoppingCart shoppingCart, Long idProduct) {
        Product product = getSellableProduct(idProduct);
        if (shoppingCart.getProductDetails() == null) {
            shoppingCart.setProductDetails(new ArrayList<>());
        }
        List<ShoppingCartDetail> productDetails = shoppingCart.getProductDetails();
        List<ShoppingCartDetail> detailsOfProduct = getDetailsInCart(shoppingCart, idProduct);
        int quantityInCart = detailsOfProduct.stream().mapToInt(ShoppingCartDetail::getQuantity).sum();
        if (quantityInCart + 1 > product.getQuantity()) {
            throw new InvalidException(MessageConstants.QUANTITY_EXCEEDS_STOCK);
        }
        Date now = new Date();
        if (detailsOfProduct.isEmpty()) {
            // Sản phẩm chưa có trong giỏ: thêm 1 dòng mới
            ShoppingCartDetail shoppingCartDetail = initOrderProductDetail(product);
            shoppingCartDetail.setStatus(ShoppingCartDetailStatus.IN_CART);
            shoppingCartDetail.setIdShoppingCart(shoppingCart.getId());
            shoppingCartDetail.setPrice(product.getPrice());
            productDetails.add(shoppingCartDetail);
        } else {
            // Đã có: chỉ tăng số lượng của dòng đó
            ShoppingCartDetail shoppingCartDetail = detailsOfProduct.get(0);
            shoppingCartDetail.setQuantity(shoppingCartDetail.getQuantity() + 1);
            shoppingCartDetail.setUpdatedAt(now);
        }
        shoppingCart.setUpdatedAt(now);
        shoppingCartRepository.save(shoppingCart);
    }

    private Product getSellableProduct(Long idProduct) {
        Optional<Product> optionalProduct = productService.findById(idProduct);
        if (optionalProduct.isEmpty()
                || optionalProduct.get().isDelete()
                || !SalesManagementConstants.STATUS_ACTIVE.equals(optionalProduct.get().getStatus())) {
            throw new InvalidException(MessageConstants.NOT_FOUND_PRODUCT);
        }
        Product product = optionalProduct.get();
        if (product.isOutOfStock() || product.getQuantity() <= 0) {
            throw new InvalidException(MessageConstants.PRODUCT_OUT_OF_STOCK);
        }
        return product;
    }

    @Override
    @Transactional
    public void removeToCart(Long idUser, Long idProduct) {
        userService.lockActiveUser(idUser);
        ShoppingCart shoppingCart = checkOrderProduct(idUser);
        if (Objects.isNull(shoppingCart) || CollectionUtils.isEmpty(shoppingCart.getProductDetails())) return;
        // Xoá hẳn các dòng của sản phẩm khỏi giỏ (orphanRemoval sẽ xoá trong DB)
        boolean removed = shoppingCart.getProductDetails().removeIf(item -> idProduct.equals(item.getIdProduct())
                && ShoppingCartDetailStatus.IN_CART.equals(item.getStatus()));
        if (removed) shoppingCart.setUpdatedAt(new Date());
    }

    @Override
    @Transactional
    public void decreaseProduct(Long idUser, Long idProduct) {
        userService.lockActiveUser(idUser);
        ShoppingCart shoppingCart = checkOrderProduct(idUser);
        if (Objects.isNull(shoppingCart)) throw new InvalidException(MessageConstants.NOT_FOUND_ORDER);
        List<ShoppingCartDetail> productInCart = getDetailsInCart(shoppingCart, idProduct);
        if (productInCart.isEmpty()) return;
        // Giảm 1 đơn vị; còn 1 thì xoá dòng đó, sản phẩm rời khỏi giỏ
        ShoppingCartDetail shoppingCartDetail = productInCart.get(productInCart.size() - 1);
        Date now = new Date();
        if (shoppingCartDetail.getQuantity() > 1) {
            shoppingCartDetail.setQuantity(shoppingCartDetail.getQuantity() - 1);
            shoppingCartDetail.setUpdatedAt(now);
        } else {
            shoppingCart.getProductDetails().remove(shoppingCartDetail);
        }
        shoppingCart.setUpdatedAt(now);
    }

    /**
     * Các dòng IN_CART của 1 sản phẩm trong giỏ (dữ liệu cũ có thể có nhiều dòng / sản phẩm).
     */
    private List<ShoppingCartDetail> getDetailsInCart(ShoppingCart shoppingCart, Long idProduct) {
        if (CollectionUtils.isEmpty(shoppingCart.getProductDetails())) return new ArrayList<>();
        return shoppingCart.getProductDetails().stream()
                .filter(item -> ShoppingCartDetailStatus.IN_CART.equals(item.getStatus())
                        && idProduct.equals(item.getIdProduct())).toList();
    }

    @Override
    @Transactional
    public void increaseProduct(Long idUser, Long idProduct) {
        userService.lockActiveUser(idUser);
        ShoppingCart shoppingCart = checkOrderProduct(idUser);
        if (Objects.isNull(shoppingCart)) throw new InvalidException(MessageConstants.NOT_FOUND_ORDER);
        addOneProductToCart(shoppingCart, idProduct);
    }

    private ShoppingCart checkOrderProduct(Long idUser) {
        User user = userService.checkExistUser(idUser);
        List<ShoppingCart> shoppingCartList = shoppingCartRepository
                .getAllByIdUserAndStatusOrderByIdAsc(user.getId(), SalesManagementConstants.STATUS_ORDER_PENDING);
        if (CollectionUtils.isEmpty(shoppingCartList)) return null;
        return shoppingCartList.get(0);
    }

    @Override
    public ShoppingCartDTO getAllProductInCart(Long idUser) throws IOException {
        ShoppingCart shoppingCart = checkOrderProduct(idUser);
        if (Objects.isNull(shoppingCart)) return new ShoppingCartDTO();
        return buildShoppingCartDTO(shoppingCart);
    }

    @Override
    public ShoppingCartDTO getAllProductInOrder(Long idShoppingCart) throws IOException {
        return buildShoppingCartDTO(checkExistOrderProduct(idShoppingCart));
    }

    /**
     * Dựng DTO cho giỏ hàng / đơn hàng.
     * - Giỏ đang PENDING: tính theo giá hiện tại của sản phẩm.
     * - Giỏ đã BOUGHT: tính theo giá đã chốt trong ShoppingCartDetail lúc thanh toán,
     *   để admin đổi giá sau này không làm thay đổi tổng tiền của đơn cũ.
     */
    private ShoppingCartDTO buildShoppingCartDTO(ShoppingCart shoppingCart) throws IOException {
        ShoppingCartDTO shoppingCartDTO = new ShoppingCartDTO();
        shoppingCartDTO.setIdOrderProduct(shoppingCart.getId());
        shoppingCartDTO.setCreateAt(shoppingCart.getCreatedAt());
        shoppingCartDTO.setStatus(shoppingCart.getStatus());
        shoppingCartDTO.setTotalPrice(String.valueOf(BigDecimal.ZERO));
        shoppingCartDTO.setShoppingCartDetailDTOList(new ArrayList<>());
        List<ShoppingCartDetail> detailsInCart = CollectionUtils.isEmpty(shoppingCart.getProductDetails())
                ? new ArrayList<>()
                : shoppingCart.getProductDetails().stream()
                .filter(item -> ShoppingCartDetailStatus.IN_CART.equals(item.getStatus())).toList();
        if (detailsInCart.isEmpty()) return shoppingCartDTO;

        boolean isBought = SalesManagementConstants.STATUS_ORDER_BOUGHT.equals(shoppingCart.getStatus());
        List<Long> idProductList = detailsInCart.stream().map(ShoppingCartDetail::getIdProduct).distinct().toList();
        Map<Long, Product> productMap = new HashMap<>();
        productService.findAllByIdProductIn(idProductList)
                .forEach(product -> productMap.put(product.getIdProduct(), product));

        List<ShoppingCartDetailDTO> productDetailDTOList = new ArrayList<>();
        BigDecimal totalValue = BigDecimal.ZERO;
        for (Long idProduct : idProductList) {
            Product product = productMap.get(idProduct);
            if (Objects.isNull(product)) continue;
            List<ShoppingCartDetail> detailsOfProduct = detailsInCart.stream()
                    .filter(item -> idProduct.equals(item.getIdProduct())).toList();
            int totalQuantity = detailsOfProduct.stream().mapToInt(ShoppingCartDetail::getQuantity).sum();

            BigDecimal total = BigDecimal.ZERO;
            for (ShoppingCartDetail detail : detailsOfProduct) {
                String unitPrice = isBought && StringUtils.isNotBlank(detail.getPrice())
                        ? detail.getPrice() : product.getPrice();
                total = total.add(toBigDecimal(unitPrice).multiply(BigDecimal.valueOf(detail.getQuantity())));
            }
            String displayPrice = isBought && StringUtils.isNotBlank(detailsOfProduct.get(0).getPrice())
                    ? detailsOfProduct.get(0).getPrice() : product.getPrice();
            // Đơn đã mua luôn hiển thị đầy đủ; giỏ đang mua thì đánh dấu sản phẩm không còn bán
            boolean available = isBought || isSellable(product);

            ShoppingCartDetailDTO shoppingCartDetailDTO = new ShoppingCartDetailDTO();
            shoppingCartDetailDTO.setId(detailsOfProduct.get(0).getId());
            shoppingCartDetailDTO.setIdOrderProduct(shoppingCart.getId());
            shoppingCartDetailDTO.setQuantity(product.getQuantity());
            shoppingCartDetailDTO.setTotalQuantity(totalQuantity);
            shoppingCartDetailDTO.setIdProduct(idProduct);
            shoppingCartDetailDTO.setProductName(product.getProductName());
            shoppingCartDetailDTO.setPrice(displayPrice);
            shoppingCartDetailDTO.setImageUrl(CommonUtils.convertToImageUrl(product.getImage()));
            shoppingCartDetailDTO.setTotalPrice(String.valueOf(total));
            shoppingCartDetailDTO.setAvailable(available);
            if (available) {
                totalValue = totalValue.add(total);
            }
            productDetailDTOList.add(shoppingCartDetailDTO);
        }
        shoppingCartDTO.setTotalPrice(String.valueOf(totalValue));
        shoppingCartDTO.setShoppingCartDetailDTOList(productDetailDTOList);
        return shoppingCartDTO;
    }

    /**
     * Sản phẩm còn bán: chưa bị xoá và đang ACTIVE.
     */
    private boolean isSellable(Product product) {
        return !product.isDelete() && SalesManagementConstants.STATUS_ACTIVE.equals(product.getStatus());
    }

    private BigDecimal toBigDecimal(String price) {
        if (StringUtils.isBlank(price)) return BigDecimal.ZERO;
        try {
            return new BigDecimal(price.trim());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private Map<Long, Integer> getQuantityInCartByProduct(ShoppingCart shoppingCart) {
        Map<Long, Integer> productIdAndQuantity = new HashMap<>();
        if (CollectionUtils.isEmpty(shoppingCart.getProductDetails())) return productIdAndQuantity;
        shoppingCart.getProductDetails().stream()
                .filter(item -> ShoppingCartDetailStatus.IN_CART.equals(item.getStatus()))
                .forEach(item -> productIdAndQuantity.merge(item.getIdProduct(), item.getQuantity(), Integer::sum));
        return productIdAndQuantity;
    }

    /**
     * Lấy giỏ của user và khoá dòng (chỉ dùng trong các luồng thanh toán có transaction).
     */
    private ShoppingCart checkCartOfUser(Long idShoppingCart, Long idUser) {
        ShoppingCart shoppingCart = shoppingCartRepository.findByIdForUpdate(idShoppingCart)
                .orElseThrow(() -> new InvalidException(MessageConstants.NOT_FOUND_ORDER));
        if (!Objects.equals(shoppingCart.getIdUser(), idUser)) {
            throw new InvalidException(MessageConstants.ORDER_IS_NOT_OF_USE);
        }
        return shoppingCart;
    }

    /**
     * Chỉ KIỂM TRA giỏ có thể thanh toán (thuộc user, không trống, sản phẩm còn bán và đủ hàng),
     * KHÔNG trừ kho, không đổi trạng thái giỏ. Việc trừ kho và chuyển giỏ sang BOUGHT chỉ làm khi
     * tạo đơn (create-payment), để không có trường hợp kho bị trừ mà không có đơn nào để huỷ / hoàn kho.
     */
    @Override
    public void changeStatus(Long idOrderProduct, Long idUser, String status) {
        userService.checkActiveUser(idUser);
        // Giỏ hàng chỉ có 2 trạng thái PENDING -> BOUGHT; chỉ chấp nhận chuyển sang BOUGHT
        if (!SalesManagementConstants.STATUS_ORDER_BOUGHT.equals(status)) {
            throw new InvalidException(MessageConstants.INVALID_ORDER_STATUS);
        }
        ShoppingCart shoppingCart = checkExistOrderProduct(idOrderProduct);
        if (!Objects.equals(shoppingCart.getIdUser(), idUser)) {
            throw new InvalidException(MessageConstants.ORDER_IS_NOT_OF_USE);
        }
        // Giỏ đã được thanh toán (qua create-payment) thì coi như thành công
        if (SalesManagementConstants.STATUS_ORDER_BOUGHT.equals(shoppingCart.getStatus())) return;
        Map<Long, Integer> productIdAndQuantity = getQuantityInCartByProduct(shoppingCart);
        if (productIdAndQuantity.isEmpty()) {
            throw new InvalidException(MessageConstants.CART_IS_EMPTY);
        }
        validateStock(productIdAndQuantity,
                productService.findAllByIdProductIn(new ArrayList<>(productIdAndQuantity.keySet())));
    }

    /**
     * Kiểm tra mọi sản phẩm trong giỏ còn tồn tại, còn bán và đủ hàng.
     */
    private void validateStock(Map<Long, Integer> productIdAndQuantity, Set<Product> productSet) {
        if (productSet.size() != productIdAndQuantity.size()) {
            throw new InvalidException(MessageConstants.NOT_FOUND_PRODUCT);
        }
        for (Product product : productSet) {
            if (!isSellable(product)) {
                throw new InvalidException(MessageConstants.PRODUCT_NOT_AVAILABLE + ": " + product.getProductName());
            }
            int value = productIdAndQuantity.get(product.getIdProduct());
            if (product.getQuantity() < value) {
                throw new InvalidException(MessageConstants.QUANTITY_EXCEEDS_STOCK + ": " + product.getProductName());
            }
        }
    }

    @Override
    @Transactional
    public String checkoutForOrder(Long idShoppingCart, Long idUser) {
        ShoppingCart shoppingCart = checkCartOfUser(idShoppingCart, idUser);
        if (getQuantityInCartByProduct(shoppingCart).isEmpty()) {
            throw new InvalidException(MessageConstants.CART_IS_EMPTY);
        }
        // Giỏ PENDING thì thanh toán (trừ kho, chốt giá); giỏ BOUGHT có từ trước (khi change-status còn trừ kho) thì dùng lại
        if (!SalesManagementConstants.STATUS_ORDER_BOUGHT.equals(shoppingCart.getStatus())) {
            checkout(shoppingCart);
        }
        // Tổng tiền tính theo giá đã chốt trong từng dòng chi tiết
        BigDecimal total = shoppingCart.getProductDetails().stream()
                .filter(item -> ShoppingCartDetailStatus.IN_CART.equals(item.getStatus()))
                .map(item -> toBigDecimal(item.getPrice()).multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return String.valueOf(total);
    }

    /**
     * Thanh toán giỏ PENDING: kiểm tra sản phẩm còn bán và đủ hàng, trừ kho,
     * chốt giá vào từng dòng chi tiết rồi chuyển giỏ sang BOUGHT.
     */
    private void checkout(ShoppingCart shoppingCart) {
        Map<Long, Integer> productIdAndQuantity = getQuantityInCartByProduct(shoppingCart);
        if (productIdAndQuantity.isEmpty()) {
            throw new InvalidException(MessageConstants.CART_IS_EMPTY);
        }

        // Khoá các dòng sản phẩm: giao dịch khác muốn trừ cùng sản phẩm phải chờ, rồi đọc lại tồn kho mới nhất
        Set<Product> productSet = productService.findAllByIdProductInForUpdate(new ArrayList<>(productIdAndQuantity.keySet()));
        // Kiểm tra tất cả sản phẩm còn bán và đủ hàng trước khi trừ kho
        validateStock(productIdAndQuantity, productSet);
        Date now = new Date();
        Map<Long, String> priceByProduct = new HashMap<>();
        for (Product product : productSet) {
            int value = productIdAndQuantity.get(product.getIdProduct());
            product.setQuantity(product.getQuantity() - value);
            product.setOutOfStock(product.getQuantity() <= 0);
            product.setUpdatedAt(now);
            priceByProduct.put(product.getIdProduct(), product.getPrice());
        }
        productService.saveAll(productSet);

        // Chốt giá tại thời điểm thanh toán vào từng dòng chi tiết
        shoppingCart.getProductDetails().stream()
                .filter(item -> ShoppingCartDetailStatus.IN_CART.equals(item.getStatus()))
                .forEach(item -> {
                    item.setPrice(priceByProduct.get(item.getIdProduct()));
                    item.setUpdatedAt(now);
                });
        shoppingCart.setStatus(SalesManagementConstants.STATUS_ORDER_BOUGHT);
        shoppingCart.setUpdatedAt(now);
        shoppingCartRepository.save(shoppingCart);
    }

    @Override
    @Transactional
    public void restoreStock(Long idShoppingCart) {
        ShoppingCart shoppingCart = checkExistOrderProduct(idShoppingCart);
        // Chỉ giỏ đã thanh toán (đã trừ kho) mới cần hoàn kho
        if (!SalesManagementConstants.STATUS_ORDER_BOUGHT.equals(shoppingCart.getStatus())) return;
        Map<Long, Integer> productIdAndQuantity = getQuantityInCartByProduct(shoppingCart);
        if (productIdAndQuantity.isEmpty()) return;
        Set<Product> productSet = productService.findAllByIdProductInForUpdate(new ArrayList<>(productIdAndQuantity.keySet()));
        Date now = new Date();
        for (Product product : productSet) {
            product.setQuantity(product.getQuantity() + productIdAndQuantity.get(product.getIdProduct()));
            product.setOutOfStock(product.getQuantity() <= 0);
            product.setUpdatedAt(now);
        }
        productService.saveAll(productSet);
    }

    private ShoppingCartDetail initOrderProductDetail(Product product) {
        ShoppingCartDetail shoppingCartDetail = new ShoppingCartDetail();
        shoppingCartDetail.setIdProduct(product.getIdProduct());
        shoppingCartDetail.setCreatedAt(new Date());
        shoppingCartDetail.setQuantity(1);
        return shoppingCartDetail;
    }
}
