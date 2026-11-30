package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.entity.Notice;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 站点通知 Mapper
 */
@Mapper
public interface NoticeMapper {

    List<Notice> selectPage(@Param("keyword") String keyword,
                            @Param("offset") int offset,
                            @Param("size") int size);

    int countPage(@Param("keyword") String keyword);

    Notice selectById(@Param("id") Long id);

    int insert(Notice notice);

    int deleteById(@Param("id") Long id);
}