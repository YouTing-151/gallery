package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.GoodsQuery;
import com.gallery.gallerybackend.dto.GoodsRequest;
import com.gallery.gallerybackend.dto.GoodsStockRequest;
import com.gallery.gallerybackend.dto.GoodsVO;
import com.gallery.gallerybackend.dto.PageResult;

/**
 * 商品业务接口
 */
public interface GoodsService {

    PageResult<GoodsVO> page(GoodsQuery query);

    GoodsVO detail(Long id);

    Long create(GoodsRequest request);

    void update(Long id, GoodsRequest request);

    void updateStatus(Long id, Integer status);

    void updatePriceAndStock(Long id, GoodsStockRequest request);

    void delete(Long id);
}