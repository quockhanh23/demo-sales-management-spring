package com.example.quanlybanhang.common;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import com.example.quanlybanhang.constant.SalesManagementConstants;
import com.example.quanlybanhang.constant.UploadFileConstant;
import com.example.quanlybanhang.exception.InvalidException;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

public class CommonUtils {

    private static final int MAX_PAGE_SIZE = 100;

    /**
     * Kiểm tra tham số phân trang (page tính từ 0) và tạo Pageable.
     */
    public static Pageable toPageable(int page, int size) {
        // Vị trí bắt đầu (page * size) phải vừa kiểu int, nếu không câu truy vấn sẽ lỗi
        if (page < 0 || size <= 0 || size > MAX_PAGE_SIZE || (long) page * size > Integer.MAX_VALUE) {
            throw new InvalidException("Tham số phân trang không hợp lệ");
        }
        return PageRequest.of(page, size);
    }

    /**
     * Chuẩn bị từ khoá cho câu JPQL "like ... escape '!'": bỏ dấu cách thừa, ký tự % và _ tìm đúng nghĩa đen.
     */
    public static String toLikeKeyword(String keyword) {
        return StringUtils.trimToEmpty(keyword).replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    /** 0 giờ của ngày theo múi giờ máy chủ */
    public static Date startOfDay(LocalDate day) {
        return Date.from(day.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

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
}
