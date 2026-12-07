package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.dto.AuditLogQuery;
import com.gallery.gallerybackend.dto.AuditLogVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.service.AuditLogService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 审计日志查询接口（仅管理员/博主可见）
 */
@RestController
@RequestMapping("/api/admin/audit-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @PreAuthorize("@perm.has('audit:list')")
    public Result<PageResult<AuditLogVO>> page(AuditLogQuery query) {
        return Result.success(auditLogService.page(query));
    }
}
