package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.mapper.TokenBlacklistMapper;
import com.gallery.gallerybackend.service.impl.RedisTokenBlacklistStore;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Redis 版令牌黑名单测试：写入/命中/降级/过期边界
 */
@ExtendWith(MockitoExtension.class)
class RedisTokenBlacklistStoreTest {

    private static final String KEY = "gallery:token:blacklist:hash-64";

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private TokenBlacklistMapper fallbackMapper;

    @InjectMocks
    private RedisTokenBlacklistStore store;

    @Test
    @DisplayName("加入黑名单：Redis 设置与 Token 等长的过期时间，同时落库兜底")
    void addWritesRedisWithTtlAndFallbackDb() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        store.add("hash-64", 3L, LocalDateTime.now().plusMinutes(30));

        verify(valueOperations).set(eq(KEY), eq("3"), any(Duration.class));
        verify(fallbackMapper).insert(any());
        verify(fallbackMapper).deleteExpired(any());
    }

    @Test
    @DisplayName("Token 已过期：不写 Redis 也不写库")
    void addExpiredTokenDoesNothing() {
        store.add("hash-64", 3L, LocalDateTime.now().minusSeconds(1));
        verifyNoInteractions(redisTemplate, fallbackMapper);
    }

    @Test
    @DisplayName("Redis 命中直接判定为黑名单，不回查数据库")
    void isBlacklistedRedisHit() {
        when(redisTemplate.hasKey(KEY)).thenReturn(true);
        assertTrue(store.isBlacklisted("hash-64"));
        verifyNoInteractions(fallbackMapper);
    }

    @Test
    @DisplayName("Redis 未命中回查数据库")
    void isBlacklistedRedisMissFallsBackToDb() {
        when(redisTemplate.hasKey(KEY)).thenReturn(false);
        when(fallbackMapper.countValid(anyString(), any())).thenReturn(1);
        assertTrue(store.isBlacklisted("hash-64"));
        verify(fallbackMapper).countValid(eq("hash-64"), any());
    }

    @Test
    @DisplayName("Redis 连接异常自动降级查库，不影响退出登录生效")
    void isBlacklistedRedisDownFallsBackToDb() {
        when(redisTemplate.hasKey(KEY)).thenThrow(new RedisConnectionFailureException("connection refused"));
        when(fallbackMapper.countValid(anyString(), any())).thenReturn(0);
        assertFalse(store.isBlacklisted("hash-64"));
    }

    @Test
    @DisplayName("Redis 写入失败时改为落库，不抛异常")
    void addWhenRedisDownOnlyPersistsDb() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        org.mockito.Mockito.doThrow(new RedisConnectionFailureException("connection refused"))
                .when(valueOperations).set(anyString(), anyString(), any(Duration.class));

        store.add("hash-64", 3L, LocalDateTime.now().plusMinutes(30));

        verify(fallbackMapper).insert(any());
    }

    @Test
    @DisplayName("重复退出：落库冲突被吞掉，不影响 Redis 侧判断")
    void addWhenDuplicateDbRecordIgnored() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(fallbackMapper.insert(any())).thenThrow(new org.springframework.dao.DuplicateKeyException("duplicate"));

        store.add("hash-64", 3L, LocalDateTime.now().plusMinutes(30));

        verify(valueOperations).set(eq(KEY), eq("3"), any(Duration.class));
        verify(fallbackMapper, never()).deleteExpired(any());
    }

    @Test
    @DisplayName("模式标识为 redis")
    void modeIsRedis() {
        assertEquals("redis", store.mode());
    }
}
