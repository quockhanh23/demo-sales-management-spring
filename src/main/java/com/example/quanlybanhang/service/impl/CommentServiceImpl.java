package com.example.quanlybanhang.service.impl;

import com.example.quanlybanhang.constant.MessageConstants;
import com.example.quanlybanhang.constant.SalesManagementConstants;
import com.example.quanlybanhang.dto.CommentDTO;
import com.example.quanlybanhang.dto.CommentResponse;
import com.example.quanlybanhang.exception.InvalidException;
import com.example.quanlybanhang.models.Comment;
import com.example.quanlybanhang.models.Product;
import com.example.quanlybanhang.models.User;
import com.example.quanlybanhang.repository.CommentRepository;
import com.example.quanlybanhang.service.CommentService;
import com.example.quanlybanhang.service.ProductService;
import com.example.quanlybanhang.service.UserService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private static final int COMMENT_MAX_LENGTH = 500;

    private final CommentRepository commentRepository;
    private final UserService userService;
    private final ProductService productService;

    @Override
    public List<CommentResponse> findAllCommentByUserId(Long idUser) {
        return commentRepository.findCommentByUserId(idUser);
    }

    @Override
    public Page<CommentResponse> findAllCommentByProductId(Long idProduct, Pageable pageable) {
        return commentRepository.findCommentByProductId(idProduct, pageable);
    }

    @Override
    public List<CommentResponse> findAllCommentByProductIdAndUserId(Long idProduct, Long idUser) {
        return commentRepository.findAllCommentByProductIdAndUserId(idProduct, idUser);
    }

    @Override
    public void save(Comment comment) {
        if (Objects.isNull(comment)) return;
        commentRepository.save(comment);
    }

    @Override
    public void delete(Long id, Long idUser) {
        if (null == id) {
            throw new InvalidException("id null");
        }
        Comment comment = commentRepository.findById(id)
                .orElseThrow(() -> new InvalidException("Không tìm thấy bình luận"));
        // Chỉ người viết bình luận hoặc admin được xoá
        userService.checkOwnerOrAdmin(idUser, comment.getUser() == null ? null : comment.getUser().getId());
        commentRepository.delete(comment);
    }

    @Override
    public Comment createComment(CommentDTO commentDTO) {
        validateComment(commentDTO);
        User user = userService.checkExistUser(commentDTO.getIdUser());
        if (SalesManagementConstants.STATUS_USER_BANED.equals(user.getStatus())) {
            throw new InvalidException(MessageConstants.USER_HAS_BANED);
        }
        Optional<Product> productOptional = productService.findById(commentDTO.getIdProduct());
        if (productOptional.isEmpty() || productOptional.get().isDelete()) {
            throw new InvalidException(MessageConstants.NOT_FOUND_PRODUCT);
        }
        Comment comment = new Comment();
        comment.setCreatedAt(new Date());
        comment.setContent(commentDTO.getContent().trim());
        comment.setProduct(productOptional.get());
        comment.setUser(user);
        return comment;
    }

    private void validateComment(CommentDTO commentDTO) {
        if (null == commentDTO.getIdProduct() || null == commentDTO.getIdUser()) {
            throw new InvalidException("không có id người dùng hoặc id sản phẩm");
        }
        if (StringUtils.isBlank(commentDTO.getContent())) {
            throw new InvalidException("Không có nội dung bình luận");
        }
        if (commentDTO.getContent().trim().length() > COMMENT_MAX_LENGTH) {
            throw new InvalidException("Bình luận không quá " + COMMENT_MAX_LENGTH + " kí tự");
        }
    }
}
