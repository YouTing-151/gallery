package com.gallery.gallerybackend.common.audit;

import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.validation.BindingResult;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 审计参数摘要：跳过框架对象、脱敏密码与令牌、整体截断
 */
public final class AuditParamFormatter {

    /** 密码、令牌等敏感字段：password=xxx / "pwd":"xxx" 一律打码 */
    private static final Pattern SENSITIVE = Pattern.compile(
            "(?i)(password|pwd|oldPassword|newPassword|token)\\s*[=:]\\s*[^,;)}\\]]*");

    /** 单条日志的参数上限，避免撑爆列宽 */
    private static final int MAX_LENGTH = 300;

    private AuditParamFormatter() {
    }

    /**
     * 把方法入参拼成一行摘要
     */
    public static String summarize(Object[] args) {
        if (args == null || args.length == 0) {
            return "-";
        }
        List<String> parts = new ArrayList<>();
        for (Object arg : args) {
            if (arg == null || isFrameworkType(arg)) {
                continue;
            }
            parts.add(String.valueOf(arg));
        }
        if (parts.isEmpty()) {
            return "-";
        }
        String joined = SENSITIVE.matcher(String.join("; ", parts)).replaceAll("$1=***");
        return joined.length() <= MAX_LENGTH ? joined : joined.substring(0, MAX_LENGTH - 1) + "…";
    }

    /**
     * 请求、响应、会话、文件、校验结果这类对象不适合写进日志
     */
    private static boolean isFrameworkType(Object arg) {
        return arg instanceof ServletRequest || arg instanceof ServletResponse
                || arg instanceof HttpSession || arg instanceof MultipartFile
                || arg instanceof BindingResult;
    }
}
