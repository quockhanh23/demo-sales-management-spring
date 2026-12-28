package com.example.quanlybanhang.repository;

import java.util.Date;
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

    /**
     * Đơn của user theo trạng thái, mới nhất trước.
     */
    Page<OrderPayment> getAllOrderPaymentByIdUserAndOrderPaymentStatusOrderByIdDesc
            (Long idUser, OrderPaymentStatus orderPaymentStatus, Pageable pageable);

    /**
     * Mọi đơn của user, mới nhất trước.
     */
    Page<OrderPayment> getAllOrderPaymentByIdUserOrderByIdDesc(Long idUser, Pageable pageable);

    /**
     * Danh sách đơn cho admin; tham số null / false / rỗng thì bỏ qua điều kiện đó.
     * Mã đơn hàng hiện trên giao diện là idShoppingCart. overdueBefore: 0 giờ hôm nay nếu chỉ lấy đơn quá hạn.
     */
    @Query("select o from OrderPayment o left join User u on u.id = o.idUser " +
            "where (:status is null or o.orderPaymentStatus = :status) " +
            "and (:idCustomer is null or o.idUser = :idCustomer) " +
            "and (:returnRequested = false or o.returnRequestedAt is not null) " +
            "and (:overdueBefore is null " +
            "  or (o.estimatedDelivery < :overdueBefore and o.orderPaymentStatus in :notDelivered)) " +
            "and (:from is null or o.createdAt >= :from) and (:to is null or o.createdAt < :to) " +
            "and (:code = '' or cast(o.idShoppingCart as string) = :code " +
            "  or u.fullName like concat('%', :keyword, '%') escape '!' " +
            "  or u.username like concat('%', :keyword, '%') escape '!') " +
            "order by o.id desc")
    Page<OrderPayment> searchForAdmin(@Param("status") OrderPaymentStatus status,
                                      @Param("idCustomer") Long idCustomer,
                                      @Param("returnRequested") boolean returnRequested,
                                      @Param("overdueBefore") Date overdueBefore,
                                      @Param("notDelivered") List<OrderPaymentStatus> notDelivered,
                                      @Param("from") Date from,
                                      @Param("to") Date to,
                                      @Param("code") String code,
                                      @Param("keyword") String keyword,
                                      Pageable pageable);

    /**
     * Số đơn đang ở trạng thái status.
     */
    long countByOrderPaymentStatus(OrderPaymentStatus status);

    /**
     * Số đơn ở trạng thái status đang chờ duyệt trả hàng.
     */
    long countByOrderPaymentStatusAndReturnRequestedAtIsNotNull(OrderPaymentStatus status);

    /**
     * Số đơn thuộc các trạng thái statuses có ngày giao dự kiến trước thời điểm before.
     */
    long countByOrderPaymentStatusInAndEstimatedDeliveryBefore(List<OrderPaymentStatus> statuses, Date before);

    /** Ngày giao và số tiền của 1 đơn đã giao */
    interface DeliveredAmount {
        Date getDeliveredAt();

        String getAmount();
    }

    /**
     * Các đơn đã giao từ thời điểm from (lấy ngày giao trong lịch sử đơn), không tính đơn đã trả hàng.
     */
    @Query("select h.createdAt as deliveredAt, o.totalOrderAmount as amount " +
            "from OrderPaymentHistory h join OrderPayment o on o.id = h.idOrderPayment " +
            "where h.status = :delivered and o.orderPaymentStatus = :delivered and h.createdAt >= :from")
    List<DeliveredAmount> findDeliveredAmounts(@Param("delivered") OrderPaymentStatus delivered,
                                               @Param("from") Date from);

    interface SoldProduct {
        Long getIdProduct();

        Long getSoldQuantity();
    }

    /** Sản phẩm bán được nhiều nhất trong các đơn đã giao */
    @Query("select d.idProduct as idProduct, sum(d.quantity) as soldQuantity " +
            "from ShoppingCartDetail d join OrderPayment o on o.idShoppingCart = d.idShoppingCart " +
            "where d.status = :detailStatus and o.orderPaymentStatus = :delivered " +
            "group by d.idProduct order by sum(d.quantity) desc, d.idProduct desc")
    List<SoldProduct> findBestSellers(@Param("detailStatus") ShoppingCartDetailStatus detailStatus,
                                      @Param("delivered") OrderPaymentStatus delivered, Pageable pageable);

    /**
     * Chỉ cập nhật cột quá hạn, không ghi lại cả dòng để tránh đè trạng thái đơn vừa được đổi.
     * clearAutomatically: tách các entity đã tải, để gán cờ quá hạn lên chúng không bị ghi xuống DB.
     */
    @Transactional
    @Modifying(clearAutomatically = true)
    @Query("update OrderPayment o set o.estimatedOverdue = true " +
            "where o.id in :ids and o.orderPaymentStatus in :statuses")
    void markEstimatedOverdue(@Param("ids") List<Long> ids, @Param("statuses") List<OrderPaymentStatus> statuses);

    /**
     * Giỏ hàng đã được tạo đơn chưa.
     */
    boolean existsByIdShoppingCart(Long idShoppingCart);

    /**
     * Đã có đơn nào giao tới địa chỉ này chưa.
     */
    boolean existsByIdAddress(Long idAddress);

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
