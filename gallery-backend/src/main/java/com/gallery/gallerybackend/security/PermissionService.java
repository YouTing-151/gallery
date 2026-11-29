package com.gallery.gallerybackend.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * 权限判断组件，供 @PreAuthorize("@perm.has('goods:create')") 使用。
 * 权限来源是数据库中的 角色-权限 映射，管理员改完权限后用户下一次请求即生效。
 */
@Component("perm")
public class PermissionService {

    public boolean has(String permissionCode) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(permissionCode::equals);
    }

    public boolean hasAny(String... permissionCodes) {
        for (String code : permissionCodes) {
            if (has(code)) {
                return true;
            }
        }
        return false;
    }
}
