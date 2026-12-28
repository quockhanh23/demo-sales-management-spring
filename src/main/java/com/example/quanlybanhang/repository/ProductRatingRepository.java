package com.example.quanlybanhang.repository;

import com.example.quanlybanhang.dto.StarCount;
import com.example.quanlybanhang.models.ProductRating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRatingRepository extends JpaRepository<ProductRating, Long> {

    /**
     * Số lượt đánh giá theo từng mức sao; đếm ngay trong DB, không tải từng lượt đánh giá lên.
     */
    @Query("select new com.example.quanlybanhang.dto.StarCount(r.numberOfRate, count(r)) " +
            "from ProductRating r where r.productId = :idProduct group by r.numberOfRate")
    List<StarCount> countByStar(@Param("idProduct") Long idProduct);

    /**
     * Các đánh giá của user cho sản phẩm.
     */
    List<ProductRating> findAllByIdUserAndProductId(Long idUser, Long idProduct);
}
