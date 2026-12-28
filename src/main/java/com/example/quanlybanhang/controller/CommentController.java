package com.example.quanlybanhang.controller;


import com.example.quanlybanhang.common.CommonUtils;
import com.example.quanlybanhang.dto.CommentDTO;
import com.example.quanlybanhang.dto.CommentResponse;
import com.example.quanlybanhang.models.Comment;
import com.example.quanlybanhang.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    /**
     * Bình luận của sản phẩm theo trang, mới nhất trước.
     */
    @GetMapping("/get-comment-by-product")
    public ResponseEntity<Object> getAllCommentByProduct(@RequestParam Long idProduct,
                                                         @RequestParam(defaultValue = "0", required = false) int page,
                                                         @RequestParam(defaultValue = "10", required = false) int size) {
        Page<CommentResponse> list = commentService
                .findAllCommentByProductId(idProduct, CommonUtils.toPageable(page, size));
        return new ResponseEntity<>(list, HttpStatus.OK);
    }

    /**
     * Gửi bình luận, trả về bình luận vừa lưu.
     */
    @PostMapping("/create")
    public ResponseEntity<Object> createComment(@RequestBody CommentDTO commentDTO) {
        Comment comment = commentService.createComment(commentDTO);
        commentService.save(comment);
        CommentResponse response = new CommentResponse(comment.getId(), comment.getContent(), comment.getCreatedAt(),
                comment.getUser().getId(), comment.getUser().getUsername());
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /**
     * Xoá bình luận, chỉ người viết hoặc admin được xoá.
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Object> deleteComment(@RequestParam Long idComment, @RequestParam Long idUser) {
        commentService.delete(idComment, idUser);
        return new ResponseEntity<>(HttpStatus.OK);
    }
}
