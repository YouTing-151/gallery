package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 作品视图对象
 */
@Data
public class WorkVO {

    private Long id;

    private Long collectionId;

    /** 所属合集名称，列表展示用 */
    private String collectionName;

    private String title;

    private String content;

    private String type;

    private String coverUrl;

    private String resourceUrl;

    private Integer likeCount;

    private Integer collectCount;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /** 当前登录用户是否已点赞 */
    private Boolean liked = Boolean.FALSE;

    /** 当前登录用户是否已收藏 */
    private Boolean collected = Boolean.FALSE;
}
