package com.gallery.gallerybackend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 下单请求：只传商品、数量和收货地址 id
 * 金额、订单号、收货人信息全部由服务端计算/回填，前端传什么都不作数
 */
@Data
public class OrderCreateRequest {

    @NotNull(message = "商品不能为空")
    private Long goodsId;

    @NotNull(message = "购买数量不能为空")
    @Min(value = 1, message = "购买数量至少为 1")
    @Max(value = 99, message = "单次购买不能超过 99 件")
    private Integer quantity;

    @NotNull(message = "请选择收货地址")
    private Long addressId;
}