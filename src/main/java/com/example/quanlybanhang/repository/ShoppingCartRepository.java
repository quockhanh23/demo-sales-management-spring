package com.example.quanlybanhang.repository;

import com.example.quanlybanhang.models.ShoppingCart;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShoppingCartRepository extends JpaRepository<ShoppingCart, Long> {

    /**
     * Các giỏ của user theo trạng thái, cũ nhất trước.
     */
    List<ShoppingCart> getAllByIdUserAndStatusOrderByIdAsc(Long idUser, String status);

    /**
     * Lấy giỏ và khoá dòng khi thanh toán, tránh 2 request thanh toán cùng 1 giỏ làm trừ kho 2 lần.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ShoppingCart c where c.id = :id")
    Optional<ShoppingCart> findByIdForUpdate(@Param("id") Long id);
}
