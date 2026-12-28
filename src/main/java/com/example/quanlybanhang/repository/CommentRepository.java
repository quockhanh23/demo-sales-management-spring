package com.example.quanlybanhang.repository;

import com.example.quanlybanhang.dto.CommentResponse;
import com.example.quanlybanhang.models.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;


@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {

    // Lấy bình luận kèm tên người viết trong 1 câu SQL, không tải từng User (có ảnh đại diện) và Product
    String SELECT_RESPONSE = "select new com.example.quanlybanhang.dto.CommentResponse(" +
            "c.id, c.content, c.createdAt, u.id, u.username) from Comment c left join c.user u ";

    /**
     * Bình luận của sản phẩm, mới nhất trước để bình luận vừa gửi nằm ở trang đầu.
     */
    @Query(value = SELECT_RESPONSE + "where c.product.idProduct = :idProduct order by c.id desc",
            countQuery = "select count(c) from Comment c where c.product.idProduct = :idProduct")
    Page<CommentResponse> findCommentByProductId(@Param("idProduct") Long idProduct, Pageable pageable);
}
