package com.gallery.gallerybackend.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 令牌黑名单：退出登录后由服务端记录，旧 Token 立即失效
 */
@Data
public class TokenBlacklist {

    private Long id;

    /** Token 的 SHA-256 摘要 */
    private String tokenHash;

    private Long userId;

    /** Token 原过期时间 */
    private LocalDateTime expireTime;

    private LocalDateTime createTime;
}
