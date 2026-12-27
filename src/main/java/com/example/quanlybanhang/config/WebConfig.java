package com.example.quanlybanhang.config;

import com.example.quanlybanhang.constant.UploadFileConstant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

@Configuration
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
public class WebConfig implements WebMvcConfigurer {
    @Value("${app.upload.image-dir}")
    private String imageDir;

    /**
     * Dùng filter thay cho addCorsMappings: lỗi xảy ra trước khi tìm được controller (ví dụ ảnh vượt quá dung lượng)
     * vẫn có header CORS, nếu không trình duyệt chặn và frontend không đọc được thông báo lỗi.
     */
    @Bean
    public FilterRegistrationBean<CorsFilter> corsFilter() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:4200"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        FilterRegistrationBean<CorsFilter> registration = new FilterRegistrationBean<>(new CorsFilter(source));
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }

    /**
     * Đọc ảnh trực tiếp từ thư mục upload để ảnh vừa tải lên hiển thị được ngay, không cần build lại.
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler(UploadFileConstant.IMAGE_URL_PREFIX + "**")
                // Phải có dấu "/" ở cuối thì Spring mới hiểu đây là thư mục
                .addResourceLocations("file:" + StringUtils.cleanPath(imageDir) + "/", "classpath:/static/images/");
    }
}
