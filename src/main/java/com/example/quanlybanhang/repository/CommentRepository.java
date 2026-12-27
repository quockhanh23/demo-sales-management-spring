package com.example.quanlybanhang.repository;

import com.example.quanlybanhang.dto.CommentResponse;
import com.example.quanlybanhang.models.Comment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {

    // Lấy bình luận kèm tên người viết trong 1 câu SQL, không tải từng User (có ảnh đại diện) và Product
    String SELECT_RESPONSE = "select new com.example.quanlybanhang.dto.CommentResponse(" +
            "c.id, c.content, c.createdAt, u.id, u.username) from Comment c left join c.user u ";

    @Query(SELECT_RESPONSE + "where u.id = :idUser order by c.id")
    List<CommentResponse> findCommentByUserId(@Param("idUser") Long idUser);

    // Mới nhất trước, để bình luận vừa gửi nằm ở trang đầu
    @Query(value = SELECT_RESPONSE + "where c.product.idProduct = :idProduct order by c.id desc",
            countQuery = "select count(c) from Comment c where c.product.idProduct = :idProduct")
    Page<CommentResponse> findCommentByProductId(@Param("idProduct") Long idProduct, Pageable pageable);

    @Query(SELECT_RESPONSE + "where c.product.idProduct = :idProduct and u.id = :idUser order by c.id")
    List<CommentResponse> findAllCommentByProductIdAndUserId(@Param("idProduct") Long idProduct,
                                                             @Param("idUser") Long idUser);
}
