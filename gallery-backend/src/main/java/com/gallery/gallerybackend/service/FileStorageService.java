package com.gallery.gallerybackend.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * 文件存储服务：把上传文件落到本地目录，返回可直接访问的相对 URL
 */
public interface FileStorageService {

    String store(MultipartFile file);
}