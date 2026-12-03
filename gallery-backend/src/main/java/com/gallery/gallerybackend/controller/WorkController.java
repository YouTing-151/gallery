package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.WorkQuery;
import com.gallery.gallerybackend.dto.WorkRequest;
import com.gallery.gallerybackend.dto.WorkVO;
import com.gallery.gallerybackend.service.WorkService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 作品接口
 */
@RestController
@RequestMapping("/api/works")
public class WorkController {

    private final WorkService workService;

    public WorkController(WorkService workService) {
        this.workService = workService;
    }

    @GetMapping
    @PreAuthorize("@perm.has('work:list')")
    public Result<PageResult<WorkVO>> page(WorkQuery query) {
        return Result.success(workService.page(query));
    }

    /** 路径限定为数字，避免与 /api/works/collected 等字面量路径冲突 */
    @GetMapping("/{id:\\d+}")
    @PreAuthorize("@perm.has('work:list')")
    public Result<WorkVO> detail(@PathVariable Long id) {
        return Result.success(workService.detail(id));
    }

    @PostMapping
    @PreAuthorize("@perm.has('work:create')")
    public Result<Long> create(@Valid @RequestBody WorkRequest request) {
        return Result.success(workService.create(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@perm.has('work:update')")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody WorkRequest request) {
        workService.update(id, request);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@perm.has('work:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        workService.delete(id);
        return Result.success();
    }
}
