package com.example.quanlybanhang.repository;

import com.example.quanlybanhang.models.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * Lấy các sản phẩm theo danh sách id, không khoá dòng.
     */
    Set<Product> findAllByIdProductIn(List<Long> id);

    /**
     * Lấy sản phẩm và khoá dòng (SELECT ... FOR UPDATE) để trừ / hoàn kho,
     * tránh 2 giao dịch cùng lúc làm bán quá số lượng tồn.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.idProduct in :ids order by p.idProduct") // khoá theo thứ tự id để tránh deadlock
    Set<Product> findAllByIdProductInForUpdate(@Param("ids") List<Long> ids);

    /**
     * Số sản phẩm chưa xoá trong danh mục, tính cả sản phẩm đã ẩn.
     */
    @Query(value = "select count(*) from product where id_category = :idCategory and is_delete = false", nativeQuery = true)
    long countActiveByIdCategory(@Param("idCategory") Long idCategory);

    // Giá lưu dạng chuỗi, dữ liệu cũ có thể có dấu phẩy ("12,000")
    String PRICE = "cast(replace(price, ',', '') as decimal(20, 0))";
    // Điều kiện lọc dùng chung cho câu lấy dữ liệu và câu đếm; tham số null hoặc rỗng thì bỏ qua điều kiện đó
    String SEARCH = "from product where (:productName = '' or product_name like concat('%', :productName, '%')) " +
            "and is_delete = false and status = 'ACTIVE' and (quantity > 0) = :inStock " +
            "and (:idCategory is null or id_category = :idCategory) " +
            "and (:minPrice is null or " + PRICE + " >= :minPrice) " +
            "and (:maxPrice is null or " + PRICE + " <= :maxPrice)";

    // Luôn xếp thêm theo id (mới nhất trước) để phân trang không bị trùng / sót sản phẩm giữa các trang
    String ORDER_BY = " order by id_product desc";
    String ORDER_BY_SORT = " order by case when :sort = 'PRICE_ASC' then " + PRICE + " end, " +
            "case when :sort = 'PRICE_DESC' then " + PRICE + " end desc, id_product desc";

    /**
     * Tìm sản phẩm đang bán cho người mua. productName phải được escape ký tự đại diện của LIKE trước khi truyền;
     * sort: tên của ProductSort.
     */
    @Query(value = "select * " + SEARCH + ORDER_BY_SORT, countQuery = "select count(*) " + SEARCH, nativeQuery = true)
    Page<Product> search(@Param("productName") String productName, @Param("inStock") boolean inStock,
                         @Param("idCategory") Long idCategory, @Param("minPrice") Long minPrice,
                         @Param("maxPrice") Long maxPrice, @Param("sort") String sort, Pageable pageable);

    /**
     * Sản phẩm chưa xoá cho trang quản lý; status null: cả đang bán và đã ẩn.
     */
    @Query("select p from Product p where p.isDelete = false and (:status is null or p.status = :status) " +
            "and p.quantity between :minQuantity and :maxQuantity " +
            "and (:keyword = '' or p.productName like concat('%', :keyword, '%') escape '!') order by p.idProduct desc")
    Page<Product> searchForAdmin(@Param("keyword") String keyword, @Param("status") String status,
                                 @Param("minQuantity") int minQuantity, @Param("maxQuantity") int maxQuantity,
                                 Pageable pageable);

    /**
     * Số sản phẩm chưa xoá theo trạng thái, có tồn kho từ minQuantity đến maxQuantity.
     */
    @Query("select count(p) from Product p where p.isDelete = false and p.status = :status " +
            "and p.quantity between :minQuantity and :maxQuantity")
    long countByStatusAndQuantity(@Param("status") String status, @Param("minQuantity") int minQuantity,
                                  @Param("maxQuantity") int maxQuantity);

    /**
     * Sản phẩm đã ẩn (INACTIVE) cho admin xem lại và mở bán lại.
     */
    @Query(value = "select * from product where is_delete = false and status = 'INACTIVE'" + ORDER_BY, nativeQuery = true)
    List<Product> getAllInactiveProduct();
}
