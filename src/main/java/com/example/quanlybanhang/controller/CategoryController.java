package com.example.quanlybanhang.controller;

import com.example.quanlybanhang.exception.InvalidException;
import com.example.quanlybanhang.models.Category;
import com.example.quanlybanhang.repository.CategoryRepository;
import com.example.quanlybanhang.repository.ProductRepository;
import com.example.quanlybanhang.service.UserService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private static final int CONTENT_MAX_LENGTH = 100;
    private static final String DUPLICATE_CONTENT_MESSAGE = "Danh mục này đã tồn tại";

    // Kiểm tra trùng tên và lưu phải chạy lần lượt, nếu không 2 request cùng lúc sẽ tạo 2 danh mục trùng tên
    private final Object contentLock = new Object();

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final UserService userService;

    @GetMapping("/get-all-category")
    public ResponseEntity<Object> getAllCategory() {
        List<Category> list = categoryRepository.findAll();
        if (CollectionUtils.isEmpty(list)) list = new ArrayList<>();
        return new ResponseEntity<>(list, HttpStatus.OK);
    }

    @PostMapping("/create-category")
    public ResponseEntity<Object> createCategory(@RequestBody Category category, @RequestParam Long idUser) {
        userService.checkRoleAdmin(idUser);
        category.setId(null);
        String content = validateContent(category.getContent());
        category.setCreatedAt(new Date());
        saveWithUniqueContent(category, content);
        return new ResponseEntity<>(HttpStatus.CREATED);
    }

    @DeleteMapping("/delete-category")
    public ResponseEntity<Object> deleteCategory(@RequestParam Long idCategory, @RequestParam Long idUser) {
        userService.checkRoleAdmin(idUser);
        Category category = checkExistCategory(idCategory);
        if (productRepository.countActiveByIdCategory(idCategory) > 0) {
            throw new InvalidException("Danh mục vẫn còn sản phẩm, không thể xoá");
        }
        categoryRepository.delete(category);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PostMapping("/update-category")
    public ResponseEntity<Object> updateCategory(@RequestParam Long idCategory, @RequestBody Category category,
                                                 @RequestParam Long idUser) {
        userService.checkRoleAdmin(idUser);
        Category existCategory = checkExistCategory(idCategory);
        String content = validateContent(category.getContent());
        existCategory.setUpdatedAt(new Date());
        saveWithUniqueContent(existCategory, content);
        return new ResponseEntity<>(HttpStatus.OK);
    }

    private void saveWithUniqueContent(Category category, String content) {
        synchronized (contentLock) {
            if (isDuplicateContent(content, category.getId())) {
                throw new InvalidException(DUPLICATE_CONTENT_MESSAGE);
            }
            category.setContent(content);
            categoryRepository.save(category);
        }
    }

    private Category checkExistCategory(Long idCategory) {
        return categoryRepository.findById(idCategory)
                .orElseThrow(() -> new InvalidException("Không tìm thấy danh mục"));
    }

    /**
     * So sánh trong Java vì collation của MySQL bỏ qua dấu tiếng Việt ("Mũ" và "Mủ" bị coi là giống nhau).
     * idIgnored: danh mục đang sửa, không so với chính nó.
     */
    private boolean isDuplicateContent(String content, Long idIgnored) {
        return categoryRepository.findAll().stream()
                .anyMatch(item -> !item.getId().equals(idIgnored) && content.equalsIgnoreCase(item.getContent()));
    }

    private String validateContent(String content) {
        if (StringUtils.isBlank(content)) {
            throw new InvalidException("Tên danh mục không được để trống");
        }
        String trimmed = content.trim();
        if (trimmed.length() > CONTENT_MAX_LENGTH) {
            throw new InvalidException("Tên danh mục không quá " + CONTENT_MAX_LENGTH + " kí tự");
        }
        return trimmed;
    }
}
