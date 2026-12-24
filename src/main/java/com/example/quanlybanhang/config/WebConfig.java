package com.example.quanlybanhang.config;

import com.example.quanlybanhang.constant.UploadFileConstant;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.web.config.EnableSpringDataWebSupport;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@EnableSpringDataWebSupport(pageSerializationMode = EnableSpringDataWebSupport.PageSerializationMode.VIA_DTO)
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("http://localhost:4200")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }

    /**
     * Đọc ảnh trực tiếp từ thư mục upload để ảnh vừa tải lên hiển thị được ngay, không cần build lại.
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler(UploadFileConstant.IMAGE_URL_PREFIX + "**")
                .addResourceLocations("file:" + UploadFileConstant.SRC_IMAGE_PROJECT, "classpath:/static/images/");
    }
}
