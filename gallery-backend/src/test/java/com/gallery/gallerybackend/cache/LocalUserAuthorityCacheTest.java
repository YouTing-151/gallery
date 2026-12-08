package com.gallery.gallerybackend.cache;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 进程内授权缓存测试：命中、失效、过期
 */
class LocalUserAuthorityCacheTest {

    private static final UserAuthority AUTHORITY =
            new UserAuthority(List.of("admin"), List.of("user:list", "goods:create"));

    @Test
    @DisplayName("写入后能命中，返回同样的角色与权限")
    void putThenGet() {
        LocalUserAuthorityCache cache = new LocalUserAuthorityCache(300);
        cache.put(1L, AUTHORITY);

        UserAuthority cached = cache.get(1L);
        assertNotNull(cached);
        assertEquals(List.of("admin"), cached.roleCodes());
        assertEquals(List.of("user:list", "goods:create"), cached.permissionCodes());
    }

    @Test
    @DisplayName("未写入的用户返回 null（回源数据库）")
    void missReturnsNull() {
        LocalUserAuthorityCache cache = new LocalUserAuthorityCache(300);
        assertNull(cache.get(2L));
        assertNull(cache.get(null));
    }

    @Test
    @DisplayName("失效单个用户与全部用户")
    void evict() {
        LocalUserAuthorityCache cache = new LocalUserAuthorityCache(300);
        cache.put(1L, AUTHORITY);
        cache.put(2L, AUTHORITY);

        cache.evict(1L);
        assertNull(cache.get(1L));
        assertNotNull(cache.get(2L));

        cache.evictAll();
        assertNull(cache.get(2L));
    }

    @Test
    @DisplayName("TTL 到期后自动失效")
    void expiredEntryReturnsNull() {
        LocalUserAuthorityCache cache = new LocalUserAuthorityCache(0);
        cache.put(1L, AUTHORITY);
        assertNull(cache.get(1L));
    }

    @Test
    @DisplayName("模式标识为 local")
    void modeIsLocal() {
        assertEquals("local", new LocalUserAuthorityCache(300).mode());
    }
}
