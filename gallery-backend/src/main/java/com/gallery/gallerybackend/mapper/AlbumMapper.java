package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.entity.Album;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 合集表（collection）Mapper
 */
@Mapper
public interface AlbumMapper {

    /** 查询全部合集，按 sort 升序、id 升序 */
    List<Album> selectAll();

    Album selectById(@Param("id") Long id);

    /** 统计直接子合集数量 */
    int countChildren(@Param("parentId") Long parentId);

    /** 统计该合集下直接挂载的作品数量 */
    int countWorks(@Param("collectionId") Long collectionId);

    int insert(Album album);

    int update(Album album);

    int deleteById(@Param("id") Long id);
}
