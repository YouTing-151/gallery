package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.service.FileStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * 本地文件存储：
 * 1) 只允许图片类型（按扩展名白名单，不信任 Content-Type）
 * 2) 单文件不超过 5MB
 * 3) 按 年/月 分目录存，文件名用 UUID，杜绝路径穿越和重名覆盖
 */
@Service
public class FileStorageServiceImpl implements FileStorageService {

    private static final List<String> ALLOWED_EXTENSIONS = List.of("jpg", "jpeg", "png", "gif", "webp");

    private static final long MAX_SIZE = 5L * 1024 * 1024;

    private static final DateTimeFormatter YEAR_MONTH = DateTimeFormatter.ofPattern("yyyy/MM");

    @Value("${gallery.upload.dir:uploads}")
    private String uploadDir;

    @Value("${gallery.upload.url-prefix:/uploads}")
    private String urlPrefix;

    @Override
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "请选择要上传的文件");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "图片不能超过 5MB");
        }
        String original = file.getOriginalFilename();
        String extension = extensionOf(original);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "只允许上传 jpg/jpeg/png/gif/webp 格式的图片");
        }
        String datePath = LocalDate.now().format(YEAR_MONTH);
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        try {
            Path dir = Paths.get(uploadDir, datePath).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Path target = dir.resolve(fileName).normalize();
            if (!target.startsWith(dir)) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "非法文件名");
            }
            file.transferTo(target.toFile());
        } catch (IOException e) {
            throw new BusinessException(ResultCode.SYSTEM_ERROR, "文件保存失败，请稍后重试");
        }
        return urlPrefix + "/" + datePath + "/" + fileName;
    }

    private String extensionOf(String originalFilename) {
        if (originalFilename == null) {
            return "";
        }
        int dot = originalFilename.lastIndexOf('.');
        if (dot < 0 || dot == originalFilename.length() - 1) {
            return "";
        }
        return originalFilename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}