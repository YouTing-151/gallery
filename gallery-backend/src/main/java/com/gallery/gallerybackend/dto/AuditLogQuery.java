package com.gallery.gallerybackend.dto;

import lombok.Data;

/**
 * 审计日志列表查询条件
 */
@Data
public class AuditLogQuery {

    private int page = 1;

    private int size = 10;

    /** 模块关键词 */
    private String module;

    /** 操作人账号关键词 */
    private String account;

    public int getOffset() {
        return (Math.max(page, 1) - 1) * getSize();
    }

    public int getSize() {
        return size <= 0 ? 10 : Math.min(size, 100);
    }
}
