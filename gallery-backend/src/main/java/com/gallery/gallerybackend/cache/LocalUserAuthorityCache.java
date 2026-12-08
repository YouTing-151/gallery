package com.gallery.gallerybackend.cache;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 进程内授权缓存：ConcurrentHashMap + 过期时间戳，单机部署零依赖。
 * 超过上限时整体清空，避免被大量不同用户撑爆内存。
 */
@Component
@ConditionalOnProperty(name = "gallery.cache.mode", havingValue = "local", matchIfMissing = true)
public class LocalUserAuthorityCache implements UserAuthorityCache {

    /** 最多缓存的用户数，超过就整体清空（站点用户量远小于该值） */
    private static final int MAX_ENTRIES = 5000;

    private final Map<Long, Entry> store = new ConcurrentHashMap<>();

    private final long ttlMillis;

    public LocalUserAuthorityCache(@Value("${gallery.cache.ttl-seconds:300}") long ttlSeconds) {
        this.ttlMillis = ttlSeconds * 1000L;
    }

    @Override
    public UserAuthority get(Long userId) {
        if (userId == null) {
            return null;
        }
        Entry entry = store.get(userId);
        if (entry == null) {
            return null;
        }
        if (entry.expireAt <= System.currentTimeMillis()) {
            store.remove(userId, entry);
            return null;
        }
        return entry.authority;
    }

    @Override
    public void put(Long userId, UserAuthority authority) {
        if (userId == null || authority == null) {
            return;
        }
        if (store.size() >= MAX_ENTRIES) {
            store.clear();
        }
        store.put(userId, new Entry(authority, System.currentTimeMillis() + ttlMillis));
    }

    @Override
    public void evict(Long userId) {
        if (userId != null) {
            store.remove(userId);
        }
    }

    @Override
    public void evictAll() {
        store.clear();
    }

    @Override
    public String mode() {
        return "local";
    }

    /**
     * 缓存条目：授权快照 + 过期时间戳
     */
    private record Entry(UserAuthority authority, long expireAt) {
    }
}
