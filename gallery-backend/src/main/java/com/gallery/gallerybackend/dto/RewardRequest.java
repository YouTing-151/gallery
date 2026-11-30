package com.gallery.gallerybackend.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 打赏请求：只传金额，被打赏的博主由服务端解析（单博主站点）
 */
@Data
public class RewardRequest {

    @NotNull(message = "打赏金额不能为空")
    @DecimalMin(value = "0.01", message = "打赏金额不能低于 0.01 元")
    @DecimalMax(value = "1000.00", message = "单次打赏不能超过 1000 元")
    private BigDecimal amount;
}