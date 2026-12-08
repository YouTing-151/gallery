package com.gallery.gallerybackend.service;

import java.time.LocalDateTime;

/**
 * 退出登录后的令牌黑名单存储。
 *
 * <p>两种实现按配置二选一：</p>
 * <ul>
 *   <li>db：落库（默认，本地不装 Redis 也能跑），过期记录在写入时顺带清理；</li>
 *   <li>redis：写 Redis 并设置与 Token 相同的过期时间，到期自动释放，不占用表空间。</li>
 * </ul>
 * <p>redis 实现内部保留数据库兜底：Redis 连不上时自动走库，退出登录不会失效，
 * 表现为「Redis 一级缓存 + 数据库兜底」。</p>
 */
public interface TokenBlacklistStore {

    /**
     * 把已退出的 Token 摘要加入黑名单
     *
     * @param tokenHash  Token 的 SHA-256 摘要（不存明文）
     * @param userId     所属用户
     * @param expireTime Token 自身过期时间
     */
    void add(String tokenHash, Long userId, LocalDateTime expireTime);

    /**
     * 判断 Token 摘要是否已被拉黑
     */
    boolean isBlacklisted(String tokenHash);

    /**
     * 当前实现模式：db / redis，用于启动日志与排查
     */
    String mode();
}
