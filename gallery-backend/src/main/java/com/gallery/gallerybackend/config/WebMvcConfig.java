package com.gallery.gallerybackend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Paths;

/**
 * 把本地上传目录映射成静态资源，前端可直接通过 /uploads/xxx 访问图片
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${gallery.upload.dir:uploads}")
    private String uploadDir;

    @Value("${gallery.upload.url-prefix:/uploads}")
    private String urlPrefix;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Paths.get(uploadDir).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler(urlPrefix + "/**").addResourceLocations(location);
    }
}