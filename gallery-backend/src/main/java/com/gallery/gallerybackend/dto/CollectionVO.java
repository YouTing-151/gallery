package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 合集视图对象：children 用于树形结构返回
 */
@Data
public class CollectionVO {

    private Long id;

    private String name;

    private Long parentId;

    private Integer sort;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    /** 子合集列表 */
    private List<CollectionVO> children = new ArrayList<>();
}
