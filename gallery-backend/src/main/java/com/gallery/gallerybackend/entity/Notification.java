package com.gallery.gallerybackend.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站内通知：消息、举报处理、订单/发货等事件推送给对应用户
 */
@Data
public class Notification {

    private Long id;

    /** 接收通知的用户ID */
    private Long userId;

    /** 类型：message 消息 / report 举报 / order 订单 */
    private String type;

    private String title;

    private String content;

    /** 点击后跳转的前端路由 */
    private String link;

    /** 0 未读 1 已读 */
    private Integer isRead;

    private LocalDateTime createTime;
}