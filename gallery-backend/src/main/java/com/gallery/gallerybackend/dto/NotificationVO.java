package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 通知列表项
 */
@Data
public class NotificationVO {

    private Long id;

    /** message / report / order */
    private String type;

    private String title;

    private String content;

    /** 点击后跳转的前端路由 */
    private String link;

    /** 0 未读 1 已读 */
    private Integer isRead;

    private LocalDateTime createTime;
}