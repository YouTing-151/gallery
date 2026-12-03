package com.gallery.gallerybackend.dto;

import lombok.Data;

/**
 * 作品分页查询条件
 */
@Data
public class WorkQuery {

    private int page = 1;

    private int size = 10;

    /** 标题关键词 */
    private String keyword;

    /** 所属合集ID */
    private Long collectionId;

    /** 作品类型：image/video/audio */
    private String type;

    public int getOffset() {
        return (Math.max(page, 1) - 1) * getSize();
    }

    public int getSize() {
        return size <= 0 ? 10 : Math.min(size, 100);
    }
}
