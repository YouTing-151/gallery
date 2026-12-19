package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.dto.MessageVO;
import com.gallery.gallerybackend.entity.Message;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 消息表 Mapper
 */
@Mapper
public interface MessageMapper {

    int insert(Message message);

    /** 按会话查消息，联表带出发送者昵称头像，按时间正序 */
    List<MessageVO> selectByConversation(@Param("conversationId") Long conversationId,
                                         @Param("viewerId") Long viewerId,
                                         @Param("offset") int offset,
                                         @Param("size") int size);

    int countByConversation(@Param("conversationId") Long conversationId);

    /** 把会话中对方发来的未读消息标记为已读 */
    int markRead(@Param("conversationId") Long conversationId, @Param("readerId") Long readerId);
}