package com.example.quanlybanhang.service;

import com.example.quanlybanhang.dto.CommentDTO;
import com.example.quanlybanhang.dto.CommentResponse;
import com.example.quanlybanhang.models.Comment;

import java.util.List;

public interface CommentService {

    List<CommentResponse> findAllCommentByUserId(Long idUser);

    List<CommentResponse> findAllCommentByProductId(Long idProduct);

    List<CommentResponse> findAllCommentByProductIdAndUserId(Long idProduct, Long idUser);

    void save(Comment comment);

    void delete(Long id, Long idUser);

    Comment createComment(CommentDTO commentDTO);

}
