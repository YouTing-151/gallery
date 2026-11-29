package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.util.List;

/**
 * 当前登录用户信息 + 角色 + 权限（供前端控制菜单/按钮）
 */
@Data
public class CurrentUserVO {

    private Long id;

    private String account;

    private String nickname;

    private String userCode;

    private String role;

    private String avatar;

    private List<String> roles;

    private List<String> permissions;
}
