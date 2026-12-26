package com.example.quanlybanhang.service.impl;

import com.example.quanlybanhang.common.OrderPaymentStatus;
import com.example.quanlybanhang.common.ShoppingCartDetailStatus;
import com.example.quanlybanhang.exeption.InvalidException;
import com.example.quanlybanhang.repository.OrderPaymentRepository;
import com.example.quanlybanhang.models.ProductRating;
import com.example.quanlybanhang.repository.ProductRatingRepository;
import com.example.quanlybanhang.service.ProductRatingService;
import com.example.quanlybanhang.service.ProductService;
import com.example.quanlybanhang.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ProductRatingServiceImpl implements ProductRatingService {

    private final ProductRatingRepository productRatingRepository;
    private final OrderPaymentRepository orderPaymentRepository;
    private final UserService userService;
    private final ProductService productService;

    @Override
    public Optional<ProductRating> findById(Long id) {
        return productRatingRepository.findById(id);
    }

    @Override
    public void save(ProductRating productRating) {
        productRatingRepository.save(productRating);
    }

    @Override
    public void delete(Long id) {
        productRatingRepository.deleteById(id);
    }

    @Override
    public List<ProductRating> findAllByProductIdAndType(Long idProduct, String type) {
        List<ProductRating> productRatingList = productRatingRepository.findAllByProductIdAndNumberOfRate(idProduct, type);
        if (CollectionUtils.isEmpty(productRatingList)) productRatingList = new ArrayList<>();
        return productRatingList;
    }

    @Override
    public List<ProductRating> findAllByProductId(Long idProduct) {
        List<ProductRating> productRatingList = productRatingRepository.findAllByProductId(idProduct);
        if (CollectionUtils.isEmpty(productRatingList)) productRatingList = new ArrayList<>();
        return productRatingList;
    }

    @Override
    @Transactional
    public void rateProduct(Long idUser, Long idProduct, String type) {
        if (!List.of("1", "2", "3", "4", "5").contains(type)) {
            throw new InvalidException("Chỉ có thể đánh giá từ 1 đến 5 sao");
        }
        // Khoá user: 2 request đánh giá cùng lúc chạy lần lượt, request sau thấy và cập nhật đánh giá đã có
        userService.lockActiveUser(idUser);
        productService.checkExistProduct(idProduct);
        // Chỉ được đánh giá khi đã mua xong: có đơn giao thành công chứa sản phẩm này
        long deliveredOrders = orderPaymentRepository.countOrderContainsProduct(idUser, idProduct,
                ShoppingCartDetailStatus.IN_CART, OrderPaymentStatus.DELIVERY_SUCCESSFUL);
        if (deliveredOrders == 0) {
            throw new InvalidException("Bạn chỉ có thể đánh giá sản phẩm sau khi đã nhận hàng");
        }
        // Mỗi user chỉ có 1 đánh giá cho 1 sản phẩm: đánh giá lại thì cập nhật số sao
        ProductRating productRating = findStarByUserAndProduct(idUser, idProduct);
        if (Objects.isNull(productRating)) {
            productRating = new ProductRating();
            productRating.setProductId(idProduct);
            productRating.setIdUser(idUser);
        }
        productRating.setNumberOfRate(type);
        productRating.setCreatedAt(new Date());
        productRatingRepository.save(productRating);
    }

    @Override
    public ProductRating findStarByUserAndProduct(Long idUser, Long idProduct) {
        List<ProductRating> list = productRatingRepository.findAllByIdUserAndProductId(idUser, idProduct);
        if (!CollectionUtils.isEmpty(list)) {
            return list.get(0);
        }
        return null;
    }
}
