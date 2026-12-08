package com.gallery.gallerybackend.cache;

/**
 * 用户授权缓存（热点数据缓存）。
 *
 * <p>local：进程内 TTL 缓存，单机部署够用，也不依赖 Redis；
 * redis：写 Redis，多实例部署时共享，角色权限变更后主动失效。</p>
 */
public interface UserAuthorityCache {

    /**
     * 取缓存，未命中或已过期返回 null
     */
    UserAuthority get(Long userId);

    /**
     * 写入缓存，有效期由 gallery.cache.ttl-seconds 控制
     */
    void put(Long userId, UserAuthority authority);

    /**
     * 失效单个用户（分配角色、禁用账号后调用）
     */
    void evict(Long userId);

    /**
     * 全部失效（角色-权限矩阵变更后调用）
     */
    void evictAll();

    /**
     * 当前实现：local / redis
     */
    String mode();
}
