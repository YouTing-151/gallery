package com.gallery.gallerybackend.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 权限判断组件单元测试：验证 @PreAuthorize("@perm.has(...)") 的判定依据
 */
class PermissionServiceTest {

    private final PermissionService permissionService = new PermissionService();

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void loginWith(List<String> authorities) {
        LoginUser loginUser = new LoginUser(1L, "admin01", "管理员", "admin",
                List.of("admin"), List.of("user:list"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(loginUser, null,
                        authorities.stream().map(SimpleGrantedAuthority::new).toList()));
    }

    @Test
    @DisplayName("拥有该权限时返回 true")
    void hasPermission() {
        loginWith(List.of("user:list", "role:assign-perm"));
        assertTrue(permissionService.has("role:assign-perm"));
    }

    @Test
    @DisplayName("无该权限时返回 false")
    void hasNoPermission() {
        loginWith(List.of("user:list"));
        assertFalse(permissionService.has("user:delete"));
    }

    @Test
    @DisplayName("未登录时一律 false")
    void anonymousHasNothing() {
        assertFalse(permissionService.has("user:list"));
    }

    @Test
    @DisplayName("hasAny：命中任意一个即可")
    void hasAnyPermission() {
        loginWith(List.of("goods:list"));
        assertTrue(permissionService.hasAny("goods:create", "goods:list"));
        assertFalse(permissionService.hasAny("goods:create", "goods:delete"));
    }
}
