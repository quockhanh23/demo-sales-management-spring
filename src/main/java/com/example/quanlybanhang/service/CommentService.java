package com.example.quanlybanhang.service;

import com.example.quanlybanhang.dto.CommentDTO;
import com.example.quanlybanhang.dto.CommentResponse;
import com.example.quanlybanhang.models.Comment;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CommentService {

    List<CommentResponse> findAllCommentByUserId(Long idUser);

    Page<CommentResponse> findAllCommentByProductId(Long idProduct, Pageable pageable);

    List<CommentResponse> findAllCommentByProductIdAndUserId(Long idProduct, Long idUser);

    void save(Comment comment);

    void delete(Long id, Long idUser);

    Comment createComment(CommentDTO commentDTO);

}
