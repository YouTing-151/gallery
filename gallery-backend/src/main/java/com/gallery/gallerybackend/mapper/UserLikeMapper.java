package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.entity.UserLike;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 点赞表 Mapper
 */
@Mapper
public interface UserLikeMapper {

    int countByUserAndWork(@Param("userId") Long userId, @Param("workId") Long workId);

    int insert(UserLike userLike);

    /** 返回受影响行数，0 表示本来就没点过赞 */
    int deleteByUserAndWork(@Param("userId") Long userId, @Param("workId") Long workId);
}
