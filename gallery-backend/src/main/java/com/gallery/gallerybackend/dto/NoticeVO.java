package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站点通知视图对象
 */
@Data
public class NoticeVO {

    private Long id;

    private String title;

    private String content;

    private LocalDateTime createTime;
}