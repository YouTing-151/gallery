package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 审计日志展示对象
 */
@Data
public class AuditLogVO {

    private Long id;

    private Long userId;

    private String account;

    private String module;

    private String action;

    private String params;

    private String ip;

    private Boolean success;

    private String errorMsg;

    private Integer costMs;

    private LocalDateTime createTime;
}
