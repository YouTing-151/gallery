package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评论视图对象，带评论人昵称、头像、评分与点赞信息
 */
@Data
public class CommentVO {

    private Long id;

    private Long workId;

    private Long userId;

    private String content;

    /** 评分 1-5 星 */
    private Integer rating;

    /** 评论点赞数 */
    private Integer likeCount;

    /** 当前登录用户是否点赞过这条评论（游客为 false） */
    private Boolean liked;

    /** 评论人昵称 */
    private String nickname;

    /** 评论人头像 */
    private String avatar;

    /** 评论人角色（用于判断能否私信：user / blogger 可私信） */
    private String role;

    /** 评论人身份编号（重名时用于区分，如 USER0000004） */
    private String userCode;

    private LocalDateTime createTime;
}