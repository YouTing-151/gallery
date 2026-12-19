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

    /** 按作品分页查询评论，按评论时间倒序，联表带出昵称头像，并标记当前用户是否点赞 */
    List<CommentVO> selectPageByWorkId(@Param("workId") Long workId,
                                       @Param("userId") Long userId,
                                       @Param("offset") int offset,
                                       @Param("size") int size);

    int countByWorkId(@Param("workId") Long workId);

    Comment selectById(@Param("id") Long id);

    int insert(Comment comment);

    int deleteById(@Param("id") Long id);

    /** 评论点赞：写入评论点赞表 */
    int insertLike(@Param("commentId") Long commentId, @Param("userId") Long userId);

    /** 取消评论点赞：删除点赞记录 */
    int deleteLike(@Param("commentId") Long commentId, @Param("userId") Long userId);

    int countLike(@Param("commentId") Long commentId, @Param("userId") Long userId);

    int increaseLikeCount(@Param("id") Long id);

    int decreaseLikeCount(@Param("id") Long id);

    /** 删除某条评论下的全部点赞记录（删评论时调用） */
    int deleteLikesByCommentId(@Param("commentId") Long commentId);
}