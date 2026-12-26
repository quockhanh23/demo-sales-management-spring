package com.example.quanlybanhang.service;

import com.example.quanlybanhang.constant.UploadFileConstant;
import com.example.quanlybanhang.exception.InvalidException;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;

@Service
public class UploadFileService {

    public void directoryCreateInHardDrive() {
        File dir = new File(UploadFileConstant.SRC_IMAGE_HARD_DRIVE);
        if (!dir.exists()) {
            if (dir.mkdir()) {
                System.out.println("Directory is created!");
            } else {
                System.out.println("Directory already exists");
                System.out.println("Failed to create directory!");
            }
        }
    }

    public void directoryCreateInProject() {
        File dir = new File(UploadFileConstant.SRC_IMAGE_PROJECT);
        if (!dir.exists()) {
            if (dir.mkdir()) {
                System.out.println("Directory is created!");
            } else {
                System.out.println("Directory already exists");
                System.out.println("Failed to create directory!");
            }
        }
    }

    /**
     * Nhận biết loại ảnh theo các byte đầu của nội dung, không tin vào tên file.
     * Không phải ảnh thì báo lỗi.
     */
    private String detectImageExtension(byte[] content) {
        // ISO_8859_1: mỗi byte thành đúng 1 kí tự
        String header = new String(content, 0, Math.min(content.length, 12), StandardCharsets.ISO_8859_1);
        if (header.startsWith("\u0089PNG")) return ".png";
        if (header.startsWith("\u00FF\u00D8\u00FF")) return ".jpg";
        if (header.startsWith("GIF8")) return ".gif";
        if (header.startsWith("RIFF") && header.startsWith("WEBP", 8)) return ".webp";
        if (header.startsWith("BM")) return ".bmp";
        throw new InvalidException("File không phải ảnh hợp lệ, chỉ nhận PNG, JPG, GIF, WEBP hoặc BMP");
    }

    /**
     * Tạo tên file mới để lưu ảnh, phần đuôi lấy theo loại ảnh thật.
     */
    public String createImageFileName(byte[] content) {
        String fileExtension = detectImageExtension(content);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy_MM_dd_HHmmss");
        // Thêm chuỗi ngẫu nhiên để 2 ảnh tải lên cùng giây không ghi đè nhau
        return sdf.format(new Date()) + "_" + UUID.randomUUID().toString().substring(0, 8) + fileExtension;
    }
}
