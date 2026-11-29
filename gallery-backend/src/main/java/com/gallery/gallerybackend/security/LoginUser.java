package com.gallery.gallerybackend.security;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 认证通过后放入 SecurityContext 的当前登录用户
 */
@Data
@AllArgsConstructor
public class LoginUser {

    private Long userId;

    private String account;

    private String nickname;

    private String role;

    /** 该用户当前拥有的角色编码（支持多角色） */
    private List<String> roles;

    /** 该用户当前拥有的权限编码，每次请求实时查库 */
    private List<String> permissions;
}
