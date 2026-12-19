package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.entity.Work;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 作品表 Mapper
 */
@Mapper
public interface WorkMapper {

    List<Work> selectPage(@Param("keyword") String keyword,
                          @Param("collectionId") Long collectionId,
                          @Param("type") String type,
                          @Param("offset") int offset,
                          @Param("size") int size);

    int countPage(@Param("keyword") String keyword,
                  @Param("collectionId") Long collectionId,
                  @Param("type") String type);

    Work selectById(@Param("id") Long id);

    int insert(Work work);

    int update(Work work);

    int deleteById(@Param("id") Long id);

    /** 当前用户是否点赞过该作品 */
    int countLike(@Param("userId") Long userId, @Param("workId") Long workId);

    /** 当前用户在给定作品集合中点赞过的作品ID */
    List<Long> selectLikedWorkIds(@Param("userId") Long userId,
                                  @Param("workIds") List<Long> workIds);

    /** 当前用户是否收藏过该作品 */
    int countCollect(@Param("userId") Long userId, @Param("workId") Long workId);

    /** 当前用户在给定作品集合中收藏过的作品ID */
    List<Long> selectCollectedWorkIds(@Param("userId") Long userId,
                                      @Param("workIds") List<Long> workIds);

    /** 点赞数 +1（由点赞模块调用） */
    int increaseLikeCount(@Param("id") Long id);

    /** 点赞数 -1，使用 GREATEST 保证不会变负数 */
    int decreaseLikeCount(@Param("id") Long id);

    /** 收藏数 +1（由收藏模块调用） */
    int increaseCollectCount(@Param("id") Long id);

    /** 收藏数 -1，使用 GREATEST 保证不会变负数 */
    int decreaseCollectCount(@Param("id") Long id);

    /** 当前用户收藏的作品列表，按收藏时间倒序 */
    List<Work> selectCollectedWorks(@Param("userId") Long userId);

    /** 全部作品被点赞总数 */
    long sumLikeCount();

    /** 全部作品被收藏总数 */
    long sumCollectCount();
}
