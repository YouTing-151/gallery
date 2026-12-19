package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.ReportHandleRequest;
import com.gallery.gallerybackend.dto.ReportQuery;
import com.gallery.gallerybackend.dto.ReportRequest;
import com.gallery.gallerybackend.dto.ReportVO;
import com.gallery.gallerybackend.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 举报接口：登录用户可举报评论/用户；博主、管理员在后台查看并处理
 */
@RestController
@RequestMapping("/api")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /** 提交举报（任意已登录用户） */
    @PostMapping("/reports")
    public Result<Long> create(@Valid @RequestBody ReportRequest request) {
        return Result.success(reportService.create(request));
    }

    /** 我提交的举报（任意已登录用户，反馈中心查看处理结果） */
    @GetMapping("/reports/mine")
    public Result<PageResult<ReportVO>> mine(ReportQuery query) {
        return Result.success(reportService.myReports(query));
    }

    /** 后台举报列表（博主 / 管理员） */
    @GetMapping("/admin/reports")
    @PreAuthorize("@perm.has('report:list')")
    public Result<PageResult<ReportVO>> page(ReportQuery query) {
        return Result.success(reportService.page(query));
    }

    /** 处理举报（博主 / 管理员） */
    @PutMapping("/admin/reports/{id}/handle")
    @PreAuthorize("@perm.has('report:handle')")
    public Result<Void> handle(@PathVariable Long id, @Valid @RequestBody ReportHandleRequest request) {
        reportService.handle(id, request);
        return Result.success();
    }
}