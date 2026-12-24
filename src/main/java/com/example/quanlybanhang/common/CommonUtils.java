package com.example.quanlybanhang.common;

import com.example.quanlybanhang.constant.SalesManagementConstants;
import com.example.quanlybanhang.constant.UploadFileConstant;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.commons.lang3.StringUtils;

public class CommonUtils {

    /**
     * Đổi đường dẫn ảnh lưu trong DB (ví dụ "src\\main\\resources\\static\\images\\a.png")
     * thành đường dẫn web "/images/a.png". Không có ảnh thì trả về ảnh mặc định.
     */
    public static String convertToImageUrl(String imagePath) {
        String fileName = StringUtils.isBlank(imagePath) ? ""
                : imagePath.substring(Math.max(imagePath.lastIndexOf('/'), imagePath.lastIndexOf('\\')) + 1).trim();
        return UploadFileConstant.IMAGE_URL_PREFIX
                + (fileName.isEmpty() ? SalesManagementConstants.DEFAULT_NO_IMAGE : fileName);
    }

    public static ObjectMapper intObjectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, false);
        objectMapper.findAndRegisterModules();
        return objectMapper;
    }
}
