package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户视图对象：只返回可公开字段，绝不返回密码
 */
@Data
public class UserVO {

    private Long id;

    private String account;

    private String nickname;

    private String userCode;

    private String role;

    private String avatar;

    private Integer status;

    private LocalDateTime createTime;

    /** 该用户拥有的角色编码（多角色） */
    private List<String> roleCodes;
}
