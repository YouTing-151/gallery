package com.gallery.gallerybackend.cache;

import java.util.List;

/**
 * 用户授权快照：一次请求需要的角色编码与权限编码。
 * 放进缓存对象里，避免每个请求都打两次数据库（角色、权限各一条 SQL）。
 */
public record UserAuthority(List<String> roleCodes, List<String> permissionCodes) {

    public UserAuthority {
        roleCodes = roleCodes == null ? List.of() : List.copyOf(roleCodes);
        permissionCodes = permissionCodes == null ? List.of() : List.copyOf(permissionCodes);
    }
}
