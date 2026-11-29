package com.gallery.gallerybackend.dto;

import lombok.Data;

/**
 * 用户列表查询条件（服务端分页 + 关键词/角色/状态筛选）
 */
@Data
public class UserQuery {

    private int page = 1;

    private int size = 10;

    /** 关键词：账号或昵称模糊匹配 */
    private String keyword;

    /** 角色编码筛选 */
    private String role;

    /** 状态筛选：1 正常 0 已禁用 */
    private Integer status;

    public int getOffset() {
        return (Math.max(page, 1) - 1) * getSize();
    }

    public int getSize() {
        if (size <= 0) {
            return 10;
        }
        return Math.min(size, 100);
    }
}
