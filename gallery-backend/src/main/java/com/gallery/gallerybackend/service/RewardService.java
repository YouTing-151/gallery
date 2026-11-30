package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.RewardQuery;
import com.gallery.gallerybackend.dto.RewardRequest;
import com.gallery.gallerybackend.dto.RewardVO;

import java.math.BigDecimal;

/**
 * 打赏业务接口
 */
public interface RewardService {

    Long create(RewardRequest request);

    PageResult<RewardVO> page(RewardQuery query);

    /** 博主收到的打赏总额 */
    BigDecimal totalAmount();
}