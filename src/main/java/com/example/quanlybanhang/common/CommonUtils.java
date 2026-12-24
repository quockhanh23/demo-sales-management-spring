package com.example.quanlybanhang.common;

import com.example.quanlybanhang.constant.SalesManagementConstants;
import com.example.quanlybanhang.constant.UploadFileConstant;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.commons.lang3.StringUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;

public class CommonUtils {

    public static byte[] convertStringImageToByte(String imageUrl) throws IOException {
        if (StringUtils.isNotEmpty(imageUrl)) {
            try {
                Path imagePath = Paths.get(imageUrl);
                // Ảnh bị mất trên ổ đĩa thì dùng ảnh mặc định thay vì làm lỗi cả API
                if (Files.isRegularFile(imagePath)) {
                    return Files.readAllBytes(imagePath);
                }
            } catch (InvalidPathException e) {
                // Đường dẫn ảnh không hợp lệ -> dùng ảnh mặc định
            }
        }
        String defaultImageURL = UploadFileConstant.SRC_IMAGE_PROJECT + SalesManagementConstants.DEFAULT_NO_IMAGE;
        return Files.readAllBytes(Paths.get(defaultImageURL));
    }

    public static ObjectMapper intObjectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        objectMapper.findAndRegisterModules();
        return objectMapper;
    }
}
