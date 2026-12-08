package com.gallery.gallerybackend.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Set;

/**
 * Redis 版授权缓存：Key 为 gallery:auth:user:{userId}，Value 为授权快照 JSON，带 TTL。
 * 多实例部署时共享；Redis 异常只是缓存失效（回源数据库），不影响业务。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "gallery.cache.mode", havingValue = "redis")
public class RedisUserAuthorityCache implements UserAuthorityCache {

    private static final String KEY_PREFIX = "gallery:auth:user:";

    private final StringRedisTemplate redisTemplate;

    private final ObjectMapper objectMapper;

    private final long ttlSeconds;

    public RedisUserAuthorityCache(StringRedisTemplate redisTemplate,
                                   ObjectMapper objectMapper,
                                   @Value("${gallery.cache.ttl-seconds:300}") long ttlSeconds) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.ttlSeconds = ttlSeconds;
    }

    @Override
    public UserAuthority get(Long userId) {
        if (userId == null) {
            return null;
        }
        try {
            String json = redisTemplate.opsForValue().get(KEY_PREFIX + userId);
            if (json == null || json.isBlank()) {
                return null;
            }
            return objectMapper.readValue(json, UserAuthority.class);
        } catch (Exception e) {
            log.warn("读取授权缓存失败，回源数据库：{}", e.getMessage());
            return null;
        }
    }

    @Override
    public void put(Long userId, UserAuthority authority) {
        if (userId == null || authority == null) {
            return;
        }
        try {
            String json = objectMapper.writeValueAsString(authority);
            redisTemplate.opsForValue().set(KEY_PREFIX + userId, json, Duration.ofSeconds(ttlSeconds));
        } catch (Exception e) {
            log.warn("写入授权缓存失败，本次请求直接使用数据库结果：{}", e.getMessage());
        }
    }

    @Override
    public void evict(Long userId) {
        if (userId == null) {
            return;
        }
        try {
            redisTemplate.delete(KEY_PREFIX + userId);
        } catch (Exception e) {
            log.warn("清除授权缓存失败：{}", e.getMessage());
        }
    }

    @Override
    public void evictAll() {
        try {
            Set<String> keys = redisTemplate.keys(KEY_PREFIX + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            log.warn("批量清除授权缓存失败：{}", e.getMessage());
        }
    }

    @Override
    public String mode() {
        return "redis";
    }
}
