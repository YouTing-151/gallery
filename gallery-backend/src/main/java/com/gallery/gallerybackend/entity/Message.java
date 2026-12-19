package com.gallery.gallerybackend.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息表
 */
@Data
public class Message {

    private Long id;

    private Long conversationId;

    private Long fromUserId;

    private String content;

    /** 对方是否已读：0 未读 1 已读 */
    private Integer isRead;

    private LocalDateTime createTime;
}