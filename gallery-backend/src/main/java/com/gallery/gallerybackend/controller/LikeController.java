package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.service.LikeService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 点赞接口
 */
@RestController
@RequestMapping("/api/works")
public class LikeController {

    private final LikeService likeService;

    public LikeController(LikeService likeService) {
        this.likeService = likeService;
    }

    @PostMapping("/{id:\\d+}/like")
    @PreAuthorize("@perm.has('like:add')")
    public Result<Void> like(@PathVariable Long id) {
        likeService.like(id);
        return Result.success();
    }

    @DeleteMapping("/{id:\\d+}/like")
    @PreAuthorize("@perm.has('like:remove')")
    public Result<Void> unlike(@PathVariable Long id) {
        likeService.unlike(id);
        return Result.success();
    }
}
