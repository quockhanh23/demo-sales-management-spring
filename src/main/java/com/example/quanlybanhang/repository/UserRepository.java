package com.example.quanlybanhang.repository;

import com.example.quanlybanhang.models.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findUserByUsername(String username);

    // Mọi user trừ chính admin đang xem
    Page<User> findAllByIdNotOrderByIdAsc(Long idAdmin, Pageable pageable);

    /**
     * Lấy user và khoá dòng: các thao tác giỏ hàng / đặt hàng của cùng 1 user chạy lần lượt,
     * tránh tạo trùng giỏ hoặc mất số lượng khi bấm nhanh nhiều lần.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);
}
