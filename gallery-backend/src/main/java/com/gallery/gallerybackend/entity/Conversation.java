package com.gallery.gallerybackend.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会话表：service 售后咨询（user_a=咨询用户，user_b=0 表示客服台）；private 用户私信
 */
@Data
public class Conversation {

    private Long id;

    /** service / private */
    private String type;

    private Long userAId;

    private Long userBId;

    private String lastMessage;

    private LocalDateTime lastTime;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}