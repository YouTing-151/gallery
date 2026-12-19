package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.dto.ConversationVO;
import com.gallery.gallerybackend.entity.Conversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 会话表 Mapper
 */
@Mapper
public interface ConversationMapper {

    Conversation selectById(@Param("id") Long id);

    Conversation selectByPair(@Param("type") String type,
                              @Param("userAId") Long userAId,
                              @Param("userBId") Long userBId);

    int insert(Conversation conversation);

    int touch(@Param("id") Long id,
              @Param("lastMessage") String lastMessage,
              @Param("lastTime") LocalDateTime lastTime);

    /** 我参与的会话（私信双方 + 我作为咨询用户的售后会话），按最后消息时间倒序 */
    List<ConversationVO> selectMine(@Param("userId") Long userId);

    /** 后台售后咨询列表：所有用户的 service 会话 */
    List<ConversationVO> selectServicePage(@Param("viewerId") Long viewerId,
                                           @Param("offset") int offset,
                                           @Param("size") int size);

    int countService();

    /** 后台用户私信列表：所有 private 会话 */
    List<ConversationVO> selectPrivatePage(@Param("viewerId") Long viewerId,
                                           @Param("offset") int offset,
                                           @Param("size") int size);

    int countPrivate();
}