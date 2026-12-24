package com.example.quanlybanhang.repository;

import com.example.quanlybanhang.models.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findCommentByUserId(Long idUser);

    @Query(value = "select * from comment where id_product = :idProduct", nativeQuery = true)
    List<Comment> findCommentByProductId(@Param("idProduct") Long idProduct);

    @Query(value = "select * from comment where id_product = :idProduct and id_user = :idUser", nativeQuery = true)
    List<Comment> findAllCommentByProductIdAndUserId(@Param("idProduct") Long idProduct,
                                                     @Param("idUser") Long idUser);
}
