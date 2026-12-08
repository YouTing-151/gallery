package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.cache.UserAuthorityCache;
import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.service.TokenBlacklistStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 健康检查接口：容器 HEALTHCHECK 与负载均衡探活使用，无需登录。
 * 顺带返回当前黑名单/缓存的实现模式，部署后一眼能确认有没有连上 Redis。
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final TokenBlacklistStore tokenBlacklistStore;

    private final UserAuthorityCache userAuthorityCache;

    @Value("${spring.application.name:gallery-backend}")
    private String appName;

    public HealthController(TokenBlacklistStore tokenBlacklistStore, UserAuthorityCache userAuthorityCache) {
        this.tokenBlacklistStore = tokenBlacklistStore;
        this.userAuthorityCache = userAuthorityCache;
    }

    @GetMapping
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("app", appName);
        data.put("tokenBlacklist", tokenBlacklistStore.mode());
        data.put("authorityCache", userAuthorityCache.mode());
        data.put("time", LocalDateTime.now().format(TIME_FORMAT));
        return Result.success(data);
    }
}
