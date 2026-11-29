package com.gallery.gallerybackend.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 角色表：blogger / admin / service / user，可扩展
 */
@Data
public class Role {

    private Long id;

    /** 角色编码，与 user 表的 role 字段对应 */
    private String code;

    /** 角色名称 */
    private String name;

    /** 角色说明 */
    private String description;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
