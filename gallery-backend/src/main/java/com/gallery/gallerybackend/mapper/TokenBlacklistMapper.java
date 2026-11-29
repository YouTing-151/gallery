package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.entity.TokenBlacklist;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

@Mapper
public interface TokenBlacklistMapper {

    int insert(TokenBlacklist record);

    /** 该 Token 是否已被拉黑（仅未过期的记录有效） */
    int countValid(@Param("tokenHash") String tokenHash, @Param("now") LocalDateTime now);

    /** 清理已过期记录 */
    int deleteExpired(@Param("now") LocalDateTime now);
}
