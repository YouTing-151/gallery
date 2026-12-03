package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 评论视图对象，带评论人昵称与头像
 */
@Data
public class CommentVO {

    private Long id;

    private Long workId;

    private Long userId;

    private String content;

    /** 评论人昵称 */
    private String nickname;

    /** 评论人头像 */
    private String avatar;

    private LocalDateTime createTime;
}
