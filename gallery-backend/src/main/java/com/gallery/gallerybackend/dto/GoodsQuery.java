package com.gallery.gallerybackend.dto;

import lombok.Data;

/**
 * 商品列表查询条件
 */
@Data
public class GoodsQuery {

    private int page = 1;

    private int size = 10;

    /** 商品名称关键词 */
    private String keyword;

    /** 状态：1上架 0下架 */
    private Integer status;

    public int getOffset() {
        return (Math.max(page, 1) - 1) * getSize();
    }

    public int getSize() {
        return size <= 0 ? 10 : Math.min(size, 100);
    }
}