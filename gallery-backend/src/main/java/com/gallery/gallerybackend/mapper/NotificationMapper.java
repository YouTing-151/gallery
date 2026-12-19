package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.dto.NotificationVO;
import com.gallery.gallerybackend.entity.Notification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 站内通知 Mapper
 */
@Mapper
public interface NotificationMapper {

    int insert(Notification notification);

    List<NotificationVO> selectPage(@Param("userId") Long userId,
                                    @Param("type") String type,
                                    @Param("unreadOnly") Boolean unreadOnly,
                                    @Param("offset") int offset,
                                    @Param("size") int size);

    int countPage(@Param("userId") Long userId,
                  @Param("type") String type,
                  @Param("unreadOnly") Boolean unreadOnly);

    long countUnread(@Param("userId") Long userId);

    int markRead(@Param("id") Long id, @Param("userId") Long userId);

    int markAllRead(@Param("userId") Long userId);

    /** 查询拥有某个权限的所有启用账号ID，用于给对应工作人员发通知 */
    List<Long> selectUserIdsByPermission(@Param("permissionCode") String permissionCode);
}