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

    Set<Product> findAllByIdProductIn(List<Long> id);

    /**
     * Lấy sản phẩm và khoá dòng (SELECT ... FOR UPDATE) để trừ / hoàn kho,
     * tránh 2 giao dịch cùng lúc làm bán quá số lượng tồn.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.idProduct in :ids order by p.idProduct") // khoá theo thứ tự id để tránh deadlock
    Set<Product> findAllByIdProductInForUpdate(@Param("ids") List<Long> ids);

    @Query(value = "select count(*) from product where id_category = :idCategory and is_delete = false", nativeQuery = true)
    long countActiveByIdCategory(@Param("idCategory") Long idCategory);

    // Điều kiện lọc dùng chung cho câu lấy dữ liệu và câu đếm
    String SEARCH_IN_STOCK = "from product where (product_name LIKE CONCAT('%', :productName, '%') OR :productName IS NULL) " +
            "and is_delete = false and status = 'ACTIVE' and quantity > 0";
    String SEARCH_OUT_STOCK = "from product where (product_name LIKE CONCAT('%', :productName, '%') OR :productName IS NULL) " +
            "and is_delete = false and status = 'ACTIVE' and quantity <= 0";
    String ALL_IN_STOCK = "from product where is_delete = false and status = 'ACTIVE' and quantity > 0";
    String ALL_OUT_STOCK = "from product where is_delete = false and status = 'ACTIVE' and quantity <= 0";
    // Sắp xếp cố định (mới nhất trước) để phân trang không bị trùng / sót sản phẩm giữa các trang
    String ORDER_BY = " order by id_product desc";

    @Query(value = "select * " + SEARCH_IN_STOCK + ORDER_BY,
            countQuery = "select count(*) " + SEARCH_IN_STOCK, nativeQuery = true)
    Page<Product> getAllSearchProductPage(@Param("productName") String productName, Pageable pageable);

    @Query(value = "select * " + SEARCH_OUT_STOCK + ORDER_BY,
            countQuery = "select count(*) " + SEARCH_OUT_STOCK, nativeQuery = true)
    Page<Product> getAllSearchProductPageOutStock(@Param("productName") String productName, Pageable pageable);

    @Query(value = "select * " + ALL_IN_STOCK + ORDER_BY,
            countQuery = "select count(*) " + ALL_IN_STOCK, nativeQuery = true)
    Page<Product> getAllProductPage(Pageable pageable);

    @Query(value = "select * " + ALL_OUT_STOCK + ORDER_BY,
            countQuery = "select count(*) " + ALL_OUT_STOCK, nativeQuery = true)
    Page<Product> getAllProductPageOutStock(Pageable pageable);

    // Sản phẩm đã ẩn (INACTIVE) cho admin xem lại và mở bán lại
    @Query(value = "select * from product where is_delete = false and status = 'INACTIVE'" + ORDER_BY, nativeQuery = true)
    List<Product> getAllInactiveProduct();
}
