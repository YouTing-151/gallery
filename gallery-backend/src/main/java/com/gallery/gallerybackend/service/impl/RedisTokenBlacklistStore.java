package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.entity.TokenBlacklist;
import com.gallery.gallerybackend.mapper.TokenBlacklistMapper;
import com.gallery.gallerybackend.service.TokenBlacklistStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Redis 版黑名单：Key 用 Token 摘要，Value 为用户 ID，过期时间与 Token 一致，
 * 过期后由 Redis 自动回收，不需要定时清理表。
 *
 * <p>数据库兜底：写入同时落库、读取 Redis 未命中（或 Redis 不可用）时回查库，
 * 保证 Redis 宕机/重启期间退出登录仍然有效。</p>
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "gallery.token-blacklist.mode", havingValue = "redis")
public class RedisTokenBlacklistStore implements TokenBlacklistStore {

    /** Key 前缀，避免与其它业务 Key 冲突 */
    private static final String KEY_PREFIX = "gallery:token:blacklist:";

    private final StringRedisTemplate redisTemplate;

    private final TokenBlacklistMapper fallbackMapper;

    public RedisTokenBlacklistStore(StringRedisTemplate redisTemplate, TokenBlacklistMapper fallbackMapper) {
        this.redisTemplate = redisTemplate;
        this.fallbackMapper = fallbackMapper;
    }

    @Override
    public void add(String tokenHash, Long userId, LocalDateTime expireTime) {
        Duration ttl = Duration.between(LocalDateTime.now(), expireTime);
        // 一秒的余量，避免刚写入就到期导致的空窗口
        if (ttl.isNegative() || ttl.isZero()) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(KEY_PREFIX + tokenHash, String.valueOf(userId), ttl);
        } catch (Exception e) {
            log.warn("Redis 写入黑名单失败，降级为数据库存储：{}", e.getMessage());
        }
        // 落库兜底：Redis 重启或不可用时仍能识别已退出的 Token
        TokenBlacklist record = new TokenBlacklist();
        record.setTokenHash(tokenHash);
        record.setUserId(userId);
        record.setExpireTime(expireTime);
        try {
            fallbackMapper.insert(record);
            fallbackMapper.deleteExpired(LocalDateTime.now());
        } catch (Exception e) {
            // 重复退出（同一 Token 已落库）不影响 Redis 侧的黑名单判断
            log.debug("黑名单落库跳过：{}", e.getMessage());
        }
    }

    @Override
    public boolean isBlacklisted(String tokenHash) {
        try {
            if (Boolean.TRUE.equals(redisTemplate.hasKey(KEY_PREFIX + tokenHash))) {
                return true;
            }
        } catch (Exception e) {
            log.warn("Redis 查询黑名单失败，降级查库：{}", e.getMessage());
        }
        return fallbackMapper.countValid(tokenHash, LocalDateTime.now()) > 0;
    }

    @Override
    public String mode() {
        return "redis";
    }
}
