package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 订单 Mapper
 */
@Mapper
public interface OrderMapper {

    int insert(Orders orders);

    Orders selectById(@Param("id") Long id);

    /**
     * 分页查询：userId 为空表示查全站（客服/管理员用）
     */
    List<Orders> selectPage(@Param("userId") Long userId,
                            @Param("status") String status,
                            @Param("keyword") String keyword,
                            @Param("offset") int offset,
                            @Param("size") int size);

    int countPage(@Param("userId") Long userId,
                  @Param("status") String status,
                  @Param("keyword") String keyword);

    /**
     * 带前置状态的更新：只有当前状态等于 expectStatus 才能改成 targetStatus
     * 返回 0 说明状态已被别人改过（并发保护）
     */
    int updateStatus(@Param("id") Long id,
                     @Param("expectStatus") String expectStatus,
                     @Param("targetStatus") String targetStatus);
}