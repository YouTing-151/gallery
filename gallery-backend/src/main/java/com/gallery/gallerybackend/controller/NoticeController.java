package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.dto.NoticeQuery;
import com.gallery.gallerybackend.dto.NoticeRequest;
import com.gallery.gallerybackend.dto.NoticeVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.service.NoticeService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 站点通知接口：登录用户可看，管理员/博主可发布与删除
 */
@RestController
@RequestMapping("/api/notices")
public class NoticeController {

    private final NoticeService noticeService;

    public NoticeController(NoticeService noticeService) {
        this.noticeService = noticeService;
    }

    @GetMapping
    @PreAuthorize("@perm.has('notice:list')")
    public Result<PageResult<NoticeVO>> page(NoticeQuery query) {
        return Result.success(noticeService.page(query));
    }

    @PostMapping
    @PreAuthorize("@perm.has('notice:create')")
    public Result<Long> create(@Valid @RequestBody NoticeRequest request) {
        return Result.success(noticeService.create(request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.has('notice:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        noticeService.delete(id);
        return Result.success();
    }
}