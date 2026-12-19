package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.CommentRequest;
import com.gallery.gallerybackend.dto.CommentVO;
import com.gallery.gallerybackend.dto.PageResult;

/**
 * 评论业务接口
 */
public interface CommentService {

    PageResult<CommentVO> page(Long workId, int page, int size);

    Long create(Long workId, CommentRequest request);

    /** 作者本人可删自己的，管理员/博主凭 comment:delete 权限可删任意 */
    void delete(Long commentId);

    /** 点赞评论（同一用户重复点赞不会重复计数） */
    void like(Long commentId);

    /** 取消点赞评论 */
    void unlike(Long commentId);
}