package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.dto.CommentVO;
import com.gallery.gallerybackend.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 评论表 Mapper
 */
@Mapper
public interface CommentMapper {

    /** 按作品分页查询评论，按评论时间倒序，联表带出昵称头像 */
    List<CommentVO> selectPageByWorkId(@Param("workId") Long workId,
                                       @Param("offset") int offset,
                                       @Param("size") int size);

    int countByWorkId(@Param("workId") Long workId);

    Comment selectById(@Param("id") Long id);

    int insert(Comment comment);

    int deleteById(@Param("id") Long id);
}
