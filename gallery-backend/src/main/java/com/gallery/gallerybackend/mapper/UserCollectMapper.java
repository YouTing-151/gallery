package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.entity.UserCollect;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 收藏表 Mapper
 */
@Mapper
public interface UserCollectMapper {

    int countByUserAndWork(@Param("userId") Long userId, @Param("workId") Long workId);

    int insert(UserCollect userCollect);

    /** 返回受影响行数，0 表示本来就没收藏过 */
    int deleteByUserAndWork(@Param("userId") Long userId, @Param("workId") Long workId);
}
