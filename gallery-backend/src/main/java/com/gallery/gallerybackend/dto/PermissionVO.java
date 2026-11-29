package com.gallery.gallerybackend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 权限视图对象
 */
@Data
@AllArgsConstructor
public class PermissionVO {

    private String code;

    private String name;

    private String module;
}
