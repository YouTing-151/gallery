package com.gallery.gallerybackend.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评论表
 */
@Data
public class Comment {

    private Long id;

    /** 所属作品ID */
    private Long workId;

    /** 评论用户ID */
    private Long userId;

    /** 评论内容 */
    private String content;

    /** 评分：1-5 星 */
    private Integer rating;

    /** 点赞数（冗余计数） */
    private Integer likeCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}