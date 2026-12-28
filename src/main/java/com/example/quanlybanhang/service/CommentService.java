package com.example.quanlybanhang.service;

import com.example.quanlybanhang.dto.CommentDTO;
import com.example.quanlybanhang.dto.CommentResponse;
import com.example.quanlybanhang.models.Comment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;


public interface CommentService {

    /**
     * Bình luận của sản phẩm theo trang, mới nhất trước.
     */
    Page<CommentResponse> findAllCommentByProductId(Long idProduct, Pageable pageable);

    /**
     * Lưu bình luận; comment null thì bỏ qua.
     */
    void save(Comment comment);

    /**
     * Xoá bình luận, chỉ người viết hoặc admin được xoá.
     */
    void delete(Long id, Long idUser);

    /**
     * Kiểm tra dữ liệu, người viết, sản phẩm rồi tạo bình luận. Chưa lưu vào DB, phải gọi save sau đó.
     */
    Comment createComment(CommentDTO commentDTO);
}
