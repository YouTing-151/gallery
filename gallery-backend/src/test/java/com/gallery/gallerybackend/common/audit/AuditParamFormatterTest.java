package com.gallery.gallerybackend.common.audit;

import com.gallery.gallerybackend.dto.LoginRequest;
import com.gallery.gallerybackend.dto.RegisterRequest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 审计参数摘要：脱敏、跳过框架对象、截断
 */
class AuditParamFormatterTest {

    @Test
    @DisplayName("密码字段被打码，不落明文")
    void passwordMasked() {
        LoginRequest request = new LoginRequest();
        request.setAccount("user01");
        request.setPassword("abc123");
        request.setRole("user");

        String summary = AuditParamFormatter.summarize(new Object[]{request});

        assertFalse(summary.contains("abc123"), "参数摘要不能出现明文密码");
        assertTrue(summary.contains("password=***"));
        assertTrue(summary.contains("user01"));
    }

    @Test
    @DisplayName("注册请求的密码同样打码")
    void registerPasswordMasked() {
        RegisterRequest request = new RegisterRequest();
        request.setAccount("newuser");
        request.setPassword("abc123456");
        request.setNickname("新访客");

        String summary = AuditParamFormatter.summarize(new Object[]{request});

        assertFalse(summary.contains("abc123456"));
        assertTrue(summary.contains("password=***"));
    }

    @Test
    @DisplayName("请求对象等框架参数不写入日志")
    void frameworkArgsSkipped() {
        String summary = AuditParamFormatter.summarize(new Object[]{new MockHttpServletRequest(), "user01"});

        assertEquals("user01", summary);
    }

    @Test
    @DisplayName("没有可记录参数时返回占位符")
    void emptyArgsPlaceholder() {
        assertEquals("-", AuditParamFormatter.summarize(null));
        assertEquals("-", AuditParamFormatter.summarize(new Object[0]));
        assertEquals("-", AuditParamFormatter.summarize(new Object[]{null}));
    }

    @Test
    @DisplayName("超长参数截断到 300 字符以内")
    void longParamsTruncated() {
        String summary = AuditParamFormatter.summarize(new Object[]{"x".repeat(800)});

        assertEquals(300, summary.length());
        assertTrue(summary.endsWith("…"));
    }
}
