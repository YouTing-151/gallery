package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品视图对象
 */
@Data
public class GoodsVO {

    private Long id;

    private String name;

    private String cover;

    private String description;

    private BigDecimal price;

    private Integer stock;

    private Integer status;

    private LocalDateTime createTime;
}