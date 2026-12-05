package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.AuditLogQuery;
import com.gallery.gallerybackend.dto.AuditLogVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.entity.AuditLog;

/**
 * 操作审计日志：写入与查询
 */
public interface AuditLogService {

    /**
     * 写入一条审计日志，失败不影响业务主流程
     */
    void record(AuditLog log);

    /**
     * 管理员分页查询审计日志
     */
    PageResult<AuditLogVO> page(AuditLogQuery query);
}
