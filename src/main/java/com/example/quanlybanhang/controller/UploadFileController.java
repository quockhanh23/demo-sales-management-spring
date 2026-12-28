package com.example.quanlybanhang.controller;

import com.example.quanlybanhang.service.UploadFileService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;

@RestController
@RequestMapping("/api/uploads")
@RequiredArgsConstructor
public class UploadFileController {

    private final UploadFileService uploadFileService;

    /**
     * Lưu ảnh vào thư mục upload với tên file mới, trả về đường dẫn file đã lưu.
     */
    @PostMapping("/uploadInProject")
    public ResponseEntity<Object> uploadInProject(@RequestParam("file") MultipartFile image) {
        try {
            byte[] content = image.getBytes();
            String fileName = uploadFileService.createImageFileName(content);
            File uploadFile = uploadFileService.createImageFile(fileName);
            FileCopyUtils.copy(content, uploadFile);
            return new ResponseEntity<>(uploadFile, HttpStatus.OK);
        } catch (IOException ex) {
            ex.printStackTrace();
            return new ResponseEntity<>(ex.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}
