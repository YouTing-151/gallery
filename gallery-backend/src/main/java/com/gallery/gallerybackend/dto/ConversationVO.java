package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话视图对象：带双方昵称头像、最后一条消息与未读数
 */
@Data
public class ConversationVO {

    private Long id;

    /** service / private */
    private String type;

    private Long userAId;

    private String userANickname;

    private String userAAvatar;

    private Long userBId;

    private String userBNickname;

    private String userBAvatar;

    private String lastMessage;

    private LocalDateTime lastTime;

    /** 当前登录人视角下的未读数 */
    private Integer unread;
}