package com.gallery.gallerybackend.dto;

import lombok.Data;

/**
 * 订单列表查询条件
 */
@Data
public class OrderQuery {

    private int page = 1;

    private int size = 10;

    /** pending/paid/shipped/done/cancelled，为空查全部 */
    private String status;

    /** 订单号关键词 */
    private String keyword;

    public int getOffset() {
        return (Math.max(page, 1) - 1) * getSize();
    }

    public int getSize() {
        return size <= 0 ? 10 : Math.min(size, 100);
    }
}