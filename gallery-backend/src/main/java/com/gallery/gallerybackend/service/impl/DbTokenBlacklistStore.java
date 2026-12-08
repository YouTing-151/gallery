package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.entity.TokenBlacklist;
import com.gallery.gallerybackend.mapper.TokenBlacklistMapper;
import com.gallery.gallerybackend.service.TokenBlacklistStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 数据库版黑名单：靠 token_blacklist 表判断，写入时顺带清理过期记录。
 * 默认实现，本地没有 Redis 也能完整跑通退出登录。
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "gallery.token-blacklist.mode", havingValue = "db", matchIfMissing = true)
public class DbTokenBlacklistStore implements TokenBlacklistStore {

    private final TokenBlacklistMapper tokenBlacklistMapper;

    public DbTokenBlacklistStore(TokenBlacklistMapper tokenBlacklistMapper) {
        this.tokenBlacklistMapper = tokenBlacklistMapper;
    }

    @Override
    public void add(String tokenHash, Long userId, LocalDateTime expireTime) {
        TokenBlacklist record = new TokenBlacklist();
        record.setTokenHash(tokenHash);
        record.setUserId(userId);
        record.setExpireTime(expireTime);
        tokenBlacklistMapper.insert(record);
        // 顺手清理已过期记录，避免表无限增长
        tokenBlacklistMapper.deleteExpired(LocalDateTime.now());
    }

    @Override
    public boolean isBlacklisted(String tokenHash) {
        return tokenBlacklistMapper.countValid(tokenHash, LocalDateTime.now()) > 0;
    }

    @Override
    public String mode() {
        return "db";
    }
}
