package com.gallery.gallerybackend.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 打赏记录视图对象
 */
@Data
public class RewardVO {

    private Long id;

    private Long userId;

    /** 打赏人昵称 */
    private String nickname;

    private BigDecimal amount;

    private LocalDateTime createTime;
}