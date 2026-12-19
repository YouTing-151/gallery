package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 消息视图对象
 */
@Data
public class MessageVO {

    private Long id;

    private Long conversationId;

    private Long fromUserId;

    private String fromNickname;

    private String fromAvatar;

    private String content;

    /** 是否是我自己发的（游客/观察者视角下恒为 false） */
    private Boolean mine;

    private LocalDateTime createTime;
}