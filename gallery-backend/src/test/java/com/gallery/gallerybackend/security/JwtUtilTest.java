package com.gallery.gallerybackend.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * JWT 工具单元测试
 */
class JwtUtilTest {

    private static final String SECRET = "gallery-test-secret-key-at-least-32-bytes-2026";

    private final JwtUtil jwtUtil = new JwtUtil(SECRET, 3600);

    @Test
    @DisplayName("签发后可解析出用户ID与账号")
    void generateAndParse() {
        String token = jwtUtil.generate(1L, "blogger01", "blogger");
        assertNotNull(token);
        Claims claims = jwtUtil.parse(token);
        assertEquals("1", claims.getSubject());
        assertEquals("blogger01", claims.get("account", String.class));
        assertEquals(1L, jwtUtil.getUserId(token));
        assertNotNull(jwtUtil.getExpiration(token));
    }

    @Test
    @DisplayName("过期Token解析失败")
    void expiredTokenShouldFail() {
        JwtUtil shortLived = new JwtUtil(SECRET, 1);
        String token = shortLived.generate(1L, "blogger01", "blogger");
        try {
            Thread.sleep(1500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        assertThrows(Exception.class, () -> shortLived.parse(token));
    }

    @Test
    @DisplayName("伪造Token解析失败")
    void forgedTokenShouldFail() {
        JwtUtil other = new JwtUtil("another-secret-key-for-forged-token-32bytes!!", 3600);
        String token = other.generate(2L, "admin01", "admin");
        assertThrows(Exception.class, () -> jwtUtil.parse(token));
    }

    @Test
    @DisplayName("Token 摘要稳定且不可逆")
    void sha256Stable() {
        assertEquals(TokenUtil.sha256("abc"), TokenUtil.sha256("abc"));
        assertEquals(64, TokenUtil.sha256("abc").length());
    }
}
