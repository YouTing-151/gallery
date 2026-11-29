package com.gallery.gallerybackend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 登录成功返回的用户信息（不含密码），附带访问令牌与权限清单
 */
@Data
@AllArgsConstructor
public class LoginResponse {

    private Long id;

    private String account;

    private String nickname;

    private String userCode;

    private String role;

    private String avatar;

    /** 访问令牌，后续请求放在 Authorization: Bearer <token> */
    private String token;

    /** 当前用户拥有的角色编码 */
    private List<String> roles;

    /** 当前用户拥有的权限编码 */
    private List<String> permissions;
}
