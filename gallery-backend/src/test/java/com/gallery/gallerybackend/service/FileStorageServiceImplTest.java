package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.service.impl.FileStorageServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 文件上传单元测试：白名单、大小限制、路径安全
 */
class FileStorageServiceImplTest {

    @TempDir
    Path tempDir;

    private FileStorageServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new FileStorageServiceImpl();
        ReflectionTestUtils.setField(service, "uploadDir", tempDir.toString());
        ReflectionTestUtils.setField(service, "urlPrefix", "/uploads");
    }

    @Test
    @DisplayName("上传 png：文件落盘且返回 /uploads 前缀的地址")
    void storeSavesFileAndReturnsUrl() {
        MockMultipartFile file = new MockMultipartFile("file", "cover.PNG",
                "image/png", new byte[]{1, 2, 3});

        String url = service.store(file);

        assertTrue(url.startsWith("/uploads/"));
        assertTrue(url.endsWith(".png"));
        Path saved = tempDir.resolve(url.substring("/uploads/".length()));
        assertTrue(Files.exists(saved));
    }

    @Test
    @DisplayName("上传 exe：扩展名不在白名单，直接拒绝")
    void storeRejectsIllegalExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "virus.exe",
                "application/octet-stream", new byte[]{1});

        BusinessException ex = assertThrows(BusinessException.class, () -> service.store(file));

        assertTrue(ex.getMessage().contains("只允许上传"));
    }

    @Test
    @DisplayName("上传空文件：拒绝")
    void storeRejectsEmptyFile() {
        MockMultipartFile file = new MockMultipartFile("file", "a.png", "image/png", new byte[0]);

        assertThrows(BusinessException.class, () -> service.store(file));
    }

    @Test
    @DisplayName("超过 5MB：拒绝，不落盘")
    void storeRejectsTooLargeFile() {
        byte[] big = new byte[5 * 1024 * 1024 + 1];
        MockMultipartFile file = new MockMultipartFile("file", "big.jpg", "image/jpeg", big);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.store(file));

        assertTrue(ex.getMessage().contains("5MB"));
    }

    @Test
    @DisplayName("文件名带路径穿越 ../：不会写到目录外")
    void storeHandlesPathTraversalName() {
        MockMultipartFile file = new MockMultipartFile("file", "../../evil.png",
                "image/png", new byte[]{1});

        String url = service.store(file);

        Path saved = tempDir.resolve(url.substring("/uploads/".length()));
        assertTrue(Files.exists(saved), "文件应落在 uploads 目录内");
        assertTrue(saved.startsWith(tempDir), "不能写到 uploads 目录之外");
    }
}