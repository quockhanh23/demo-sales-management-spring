package com.example.quanlybanhang.service;

import com.example.quanlybanhang.constant.UploadFileConstant;
import org.springframework.stereotype.Service;

import java.io.File;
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

    public String convertFileName(String fileName) {
        if (null == fileName) return "";
        int dotIndex = fileName.lastIndexOf('.');
        String fileExtension = dotIndex >= 0 ? fileName.substring(dotIndex) : "";
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy_MM_dd_HHmmss");
        // Thêm chuỗi ngẫu nhiên để 2 ảnh tải lên cùng giây không ghi đè nhau
        return sdf.format(new Date()) + "_" + UUID.randomUUID().toString().substring(0, 8) + fileExtension;
    }
}
