package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.OrderCreateRequest;
import com.gallery.gallerybackend.dto.OrderQuery;
import com.gallery.gallerybackend.dto.OrderVO;
import com.gallery.gallerybackend.dto.PageResult;

/**
 * 订单业务接口
 */
public interface OrderService {

    Long create(OrderCreateRequest request);

    void pay(Long id);

    void ship(Long id);

    void complete(Long id);

    void cancel(Long id);

    /** 客服/管理员/博主：退货退款（已付款或已发货订单 → refunded，回补库存） */
    void refund(Long id);

    PageResult<OrderVO> page(OrderQuery query);

    OrderVO detail(Long id);
}