package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单视图对象
 */
@Data
public class OrderVO {

    private Long id;

    private String orderNo;

    private Long goodsId;

    /** 商品名称（联查回填） */
    private String goodsName;

    private Integer quantity;

    private BigDecimal totalAmount;

    private String receiver;

    private String phone;

    private String address;

    /** pending/paid/shipped/done/cancelled */
    private String status;

    private LocalDateTime createTime;
}