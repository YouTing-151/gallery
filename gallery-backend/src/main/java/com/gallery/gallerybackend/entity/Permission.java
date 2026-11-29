package com.gallery.gallerybackend.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 权限表：细化到接口/操作级别，如 goods:create
 */
@Data
public class Permission {

    private Long id;

    /** 权限编码：模块:操作 */
    private String code;

    /** 权限名称 */
    private String name;

    /** 所属模块 */
    private String module;

    private String description;

    private LocalDateTime createTime;
}
