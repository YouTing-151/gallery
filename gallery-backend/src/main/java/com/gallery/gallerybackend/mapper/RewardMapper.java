package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.entity.Reward;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 打赏记录 Mapper
 */
@Mapper
public interface RewardMapper {

    int insert(Reward reward);

    List<Reward> selectPage(@Param("userId") Long userId,
                            @Param("bloggerId") Long bloggerId,
                            @Param("offset") int offset,
                            @Param("size") int size);

    int countPage(@Param("userId") Long userId, @Param("bloggerId") Long bloggerId);

    /** 博主收到的打赏累计金额 */
    BigDecimal sumAmountByBlogger(@Param("bloggerId") Long bloggerId);
}