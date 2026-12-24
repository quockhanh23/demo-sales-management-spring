package com.example.quanlybanhang.repository;

import com.example.quanlybanhang.common.OrderPaymentStatus;
import com.example.quanlybanhang.common.ShoppingCartDetailStatus;
import com.example.quanlybanhang.models.OrderPayment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderPaymentRepository extends JpaRepository<OrderPayment, Long> {

    /**
     * Lấy đơn và khoá dòng để đổi trạng thái, tránh 2 request huỷ cùng lúc làm hoàn kho 2 lần.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from OrderPayment o where o.id = :id")
    Optional<OrderPayment> findByIdForUpdate(@Param("id") Long id);

    List<OrderPayment> getAllOrderPaymentByIdUserAndOrderPaymentStatus
            (Long idUser, OrderPaymentStatus orderPaymentStatus);

    List<OrderPayment> getAllOrderPaymentByIdUser(Long idUser);

    List<OrderPayment> getAllOrderPaymentByOrderPaymentStatus(OrderPaymentStatus status);

    boolean existsByIdShoppingCart(Long idShoppingCart);

    /**
     * Đếm số đơn của user ở trạng thái orderStatus có chứa sản phẩm idProduct.
     */
    @Query("select count(o) from OrderPayment o, ShoppingCartDetail d " +
            "where o.idShoppingCart = d.idShoppingCart " +
            "and o.idUser = :idUser and d.idProduct = :idProduct " +
            "and d.status = :detailStatus and o.orderPaymentStatus = :orderStatus")
    long countOrderContainsProduct(@Param("idUser") Long idUser,
                                   @Param("idProduct") Long idProduct,
                                   @Param("detailStatus") ShoppingCartDetailStatus detailStatus,
                                   @Param("orderStatus") OrderPaymentStatus orderStatus);
}
