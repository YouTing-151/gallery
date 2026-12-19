package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 举报视图对象（后台列表用）
 */
@Data
public class ReportVO {

    private Long id;

    private Long reporterId;

    /** 举报人昵称 */
    private String reporterNickname;

    /** comment / user */
    private String targetType;

    private Long targetId;

    /** 被举报对象摘要：评论内容或被举报用户昵称 */
    private String targetSummary;

    /** 被举报对象的归属用户ID（评论的作者 / 被举报用户本人） */
    private Long targetUserId;

    private String reason;

    private String detail;

    /** pending / resolved / rejected */
    private String status;

    private Long handlerId;

    /** 处理人昵称 */
    private String handlerNickname;

    private String handleNote;

    private LocalDateTime handleTime;

    private LocalDateTime createTime;
}