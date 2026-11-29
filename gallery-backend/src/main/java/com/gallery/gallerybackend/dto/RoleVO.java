package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.util.List;

/**
 * 角色视图对象：带权限编码与绑定用户数
 */
@Data
public class RoleVO {

    private Long id;

    private String code;

    private String name;

    private String description;

    /** 该角色已分配的权限编码 */
    private List<String> permissionCodes;

    /** 绑定该角色的用户数量 */
    private Integer userCount;
}
