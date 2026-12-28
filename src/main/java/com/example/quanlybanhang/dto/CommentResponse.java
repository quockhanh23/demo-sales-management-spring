package com.example.quanlybanhang.dto;

import java.util.Date;

/**
 * Bình luận trả về cho client: chỉ gồm id và tên người viết, không kèm cả User và Product.
 */
public record CommentResponse(Long id, String content, Date createdAt, Author user) {

    public record Author(Long id, String username) {
    }

    /**
     * Dùng trong câu "select new" của CommentRepository; idUser null (bình luận không có người viết) thì user là null.
     */
    public CommentResponse(Long id, String content, Date createdAt, Long idUser, String username) {
        this(id, content, createdAt, idUser == null ? null : new Author(idUser, username));
    }
}
