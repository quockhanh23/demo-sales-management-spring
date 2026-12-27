package com.example.quanlybanhang.repository;

import com.example.quanlybanhang.common.OrderPaymentStatus;
import com.example.quanlybanhang.common.ShoppingCartDetailStatus;
import com.example.quanlybanhang.models.OrderPayment;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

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

    // Các danh sách đơn: mới nhất trước
    Page<OrderPayment> getAllOrderPaymentByIdUserAndOrderPaymentStatusOrderByIdDesc
            (Long idUser, OrderPaymentStatus orderPaymentStatus, Pageable pageable);

    Page<OrderPayment> getAllOrderPaymentByIdUserOrderByIdDesc(Long idUser, Pageable pageable);

    Page<OrderPayment> getAllOrderPaymentByOrderByIdDesc(Pageable pageable);

    Page<OrderPayment> getAllOrderPaymentByOrderPaymentStatusOrderByIdDesc(OrderPaymentStatus status, Pageable pageable);

    List<OrderPayment> getAllOrderPaymentByOrderPaymentStatusOrderByIdDesc(OrderPaymentStatus status);

    // Các đơn đang chờ duyệt trả hàng
    Page<OrderPayment> getAllOrderPaymentByOrderPaymentStatusAndReturnRequestedAtIsNotNullOrderByIdDesc
            (OrderPaymentStatus status, Pageable pageable);

    /**
     * Chỉ cập nhật cột quá hạn, không ghi lại cả dòng để tránh đè trạng thái đơn vừa được đổi.
     * clearAutomatically: tách các entity đã tải, để gán cờ quá hạn lên chúng không bị ghi xuống DB.
     */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update OrderPayment o set o.estimatedOverdue = true " +
            "where o.id in :ids and o.orderPaymentStatus in :statuses")
    void markEstimatedOverdue(@Param("ids") List<Long> ids, @Param("statuses") List<OrderPaymentStatus> statuses);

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
