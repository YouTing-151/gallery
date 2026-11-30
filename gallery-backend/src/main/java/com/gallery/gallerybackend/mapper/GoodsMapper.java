package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.entity.Goods;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商品表 Mapper
 */
@Mapper
public interface GoodsMapper {

    List<Goods> selectPage(@Param("keyword") String keyword,
                           @Param("status") Integer status,
                           @Param("offset") int offset,
                           @Param("size") int size);

    int countPage(@Param("keyword") String keyword, @Param("status") Integer status);

    Goods selectById(@Param("id") Long id);

    int insert(Goods goods);

    int update(Goods goods);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    int updatePriceAndStock(@Param("id") Long id,
                            @Param("price") BigDecimal price,
                            @Param("stock") Integer stock);

    /** 下单扣减库存，返回影响行数，0 表示库存不足 */
    int deductStock(@Param("id") Long id, @Param("quantity") int quantity);

    /** 取消订单时回补库存 */
    int restoreStock(@Param("id") Long id, @Param("quantity") int quantity);

    int deleteById(@Param("id") Long id);
}