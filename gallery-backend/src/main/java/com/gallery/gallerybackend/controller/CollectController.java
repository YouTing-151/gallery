package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.dto.WorkVO;
import com.gallery.gallerybackend.service.CollectService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 收藏接口
 */
@RestController
@RequestMapping("/api/works")
public class CollectController {

    private final CollectService collectService;

    public CollectController(CollectService collectService) {
        this.collectService = collectService;
    }

    @PostMapping("/{id:\\d+}/collect")
    @PreAuthorize("@perm.has('collect:add')")
    public Result<Void> collect(@PathVariable Long id) {
        collectService.collect(id);
        return Result.success();
    }

    @DeleteMapping("/{id:\\d+}/collect")
    @PreAuthorize("@perm.has('collect:remove')")
    public Result<Void> uncollect(@PathVariable Long id) {
        collectService.uncollect(id);
        return Result.success();
    }

    /** 我的收藏列表，路径是字面量 collected，不会与 /{id} 冲突 */
    @GetMapping("/collected")
    @PreAuthorize("@perm.has('collect:add')")
    public Result<List<WorkVO>> myCollected() {
        return Result.success(collectService.myCollected());
    }
}
