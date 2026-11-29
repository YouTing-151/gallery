package com.gallery.gallerybackend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具：签发与解析无状态登录凭证
 */
@Component
public class JwtUtil {

    private final SecretKey key;

    private final long expireSeconds;

    public JwtUtil(@Value("${gallery.jwt.secret}") String secret,
                   @Value("${gallery.jwt.expire-seconds:7200}") long expireSeconds) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireSeconds = expireSeconds;
    }

    /** 签发 Token：只放用户标识，权限每次请求从数据库实时加载 */
    public String generate(Long userId, String account, String role) {
        Date now = new Date();
        Date expire = new Date(now.getTime() + expireSeconds * 1000);
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("account", account)
                .claim("role", role)
                .issuedAt(now)
                .expiration(expire)
                .signWith(key)
                .compact();
    }

    /** 解析 Token，失败抛出 JwtException */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public Long getUserId(String token) {
        return Long.valueOf(parse(token).getSubject());
    }

    /** Token 过期时间（用于写入黑名单） */
    public Date getExpiration(String token) {
        return parse(token).getExpiration();
    }

    public long getExpireSeconds() {
        return expireSeconds;
    }
}
