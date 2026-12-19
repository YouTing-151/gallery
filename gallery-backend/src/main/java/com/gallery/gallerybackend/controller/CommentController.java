package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.Result;
import com.gallery.gallerybackend.dto.CommentRequest;
import com.gallery.gallerybackend.dto.CommentVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 评论接口：评论列表 / 发表评价（带星级）/ 删除 / 点赞 / 取消点赞
 */
@RestController
@RequestMapping("/api")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    /** 评论列表对游客开放，发表/删除/点赞仍需登录 */
    @GetMapping("/works/{id:\\d+}/comments")
    public Result<PageResult<CommentVO>> page(@PathVariable Long id,
                                              @RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return Result.success(commentService.page(id, page, size));
    }

    @PostMapping("/works/{id:\\d+}/comments")
    @PreAuthorize("@perm.has('comment:create')")
    public Result<Long> create(@PathVariable Long id, @Valid @RequestBody CommentRequest request) {
        return Result.success(commentService.create(id, request));
    }

    /** 有任一评论权限即可进入，作者本人 / 管理员的具体判断在 service 内完成 */
    @DeleteMapping("/comments/{id}")
    @PreAuthorize("@perm.hasAny('comment:create', 'comment:delete')")
    public Result<Void> delete(@PathVariable Long id) {
        commentService.delete(id);
        return Result.success();
    }

    /** 给评论点赞 */
    @PostMapping("/comments/{id:\\d+}/like")
    @PreAuthorize("@perm.has('like:add')")
    public Result<Void> like(@PathVariable Long id) {
        commentService.like(id);
        return Result.success();
    }

    /** 取消评论点赞 */
    @DeleteMapping("/comments/{id:\\d+}/like")
    @PreAuthorize("@perm.has('like:remove')")
    public Result<Void> unlike(@PathVariable Long id) {
        commentService.unlike(id);
        return Result.success();
    }
}