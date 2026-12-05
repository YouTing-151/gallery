package com.gallery.gallerybackend.entity;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 操作审计日志：记录谁在何时对哪个模块做了什么
 */
@Data
public class AuditLog {

    private Long id;

    /** 操作人ID，匿名操作为空 */
    private Long userId;

    /** 操作人账号 */
    private String account;

    /** 业务模块，如「用户管理」 */
    private String module;

    /** 操作描述，如「新增用户」 */
    private String action;

    /** 被记录的方法签名 */
    private String method;

    /** 参数摘要（截断且脱敏） */
    private String params;

    /** 来源IP */
    private String ip;

    /** 是否成功 */
    private Boolean success;

    /** 失败原因 */
    private String errorMsg;

    /** 耗时毫秒 */
    private Integer costMs;

    /** 操作时间 */
    private LocalDateTime createTime;
}
