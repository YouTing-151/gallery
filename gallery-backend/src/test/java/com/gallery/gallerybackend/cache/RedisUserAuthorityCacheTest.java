package com.gallery.gallerybackend.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Redis 授权缓存测试：序列化、反序列化、失效、Redis 异常降级
 */
@ExtendWith(MockitoExtension.class)
class RedisUserAuthorityCacheTest {

    private static final String KEY = "gallery:auth:user:1";

    private static final UserAuthority AUTHORITY =
            new UserAuthority(List.of("admin"), List.of("user:list"));

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private RedisUserAuthorityCache cache;

    private RedisUserAuthorityCache newCache() {
        return new RedisUserAuthorityCache(redisTemplate, new ObjectMapper(), 300);
    }

    @Test
    @DisplayName("写入：序列化为 JSON 并带上 TTL")
    void putSerializesWithTtl() throws Exception {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        newCache().put(1L, AUTHORITY);

        ArgumentCaptor<String> jsonCaptor = ArgumentCaptor.forClass(String.class);
        verify(valueOperations).set(eq(KEY), jsonCaptor.capture(), any(Duration.class));
        UserAuthority parsed = new ObjectMapper().readValue(jsonCaptor.getValue(), UserAuthority.class);
        assertEquals(List.of("admin"), parsed.roleCodes());
        assertEquals(List.of("user:list"), parsed.permissionCodes());
    }

    @Test
    @DisplayName("读取：JSON 反序列化为授权快照")
    void getParsesJson() throws Exception {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY)).thenReturn(new ObjectMapper().writeValueAsString(AUTHORITY));

        UserAuthority cached = newCache().get(1L);
        assertEquals(List.of("admin"), cached.roleCodes());
        assertEquals(List.of("user:list"), cached.permissionCodes());
    }

    @Test
    @DisplayName("读取：空值与非法 JSON 都视为未命中")
    void getReturnsNullOnBadValue() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY)).thenReturn(null).thenReturn("not-json");

        cache = newCache();
        assertNull(cache.get(1L));
        assertNull(cache.get(1L));
    }

    @Test
    @DisplayName("Redis 异常：读写都不抛给业务，按未命中处理")
    void redisErrorDegradesGracefully() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenThrow(new RedisConnectionFailureException("down"));

        assertNull(newCache().get(1L));
        // 写失败也只记日志
        org.mockito.Mockito.doThrow(new RedisConnectionFailureException("down"))
                .when(valueOperations).set(anyString(), anyString(), any(Duration.class));
        newCache().put(1L, AUTHORITY);
    }

    @Test
    @DisplayName("失效：删单用户 Key，批量时按前缀删除")
    void evict() {
        cache = newCache();
        cache.evict(1L);
        verify(redisTemplate).delete(KEY);

        when(redisTemplate.keys("gallery:auth:user:*")).thenReturn(Set.of(KEY, "gallery:auth:user:2"));
        cache.evictAll();
        verify(redisTemplate).delete(Set.of(KEY, "gallery:auth:user:2"));
    }

    @Test
    @DisplayName("模式标识为 redis")
    void modeIsRedis() {
        assertEquals("redis", newCache().mode());
    }
}
