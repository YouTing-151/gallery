package com.gallery.gallerybackend.dto;

import lombok.Data;

/**
 * 打赏记录查询条件
 */
@Data
public class RewardQuery {

    private int page = 1;

    private int size = 10;

    public int getOffset() {
        return (Math.max(page, 1) - 1) * getSize();
    }

    public int getSize() {
        return size <= 0 ? 10 : Math.min(size, 100);
    }
}