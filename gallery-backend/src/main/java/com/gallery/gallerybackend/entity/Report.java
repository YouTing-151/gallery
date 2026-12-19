package com.gallery.gallerybackend.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 举报表：可举报评论（comment）或用户（user）
 */
@Data
public class Report {

    private Long id;

    /** 举报人ID */
    private Long reporterId;

    /** 被举报对象类型：comment / user */
    private String targetType;

    /** 被举报对象ID */
    private Long targetId;

    /** 举报原因 */
    private String reason;

    /** 补充说明 */
    private String detail;

    /** 状态：pending / resolved / rejected */
    private String status;

    /** 处理人ID */
    private Long handlerId;

    /** 处理说明 */
    private String handleNote;

    /** 处理时间 */
    private LocalDateTime handleTime;

    /** 举报时间 */
    private LocalDateTime createTime;
}