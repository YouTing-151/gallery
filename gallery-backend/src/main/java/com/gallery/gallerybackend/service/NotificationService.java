package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.NotificationVO;
import com.gallery.gallerybackend.dto.PageResult;

/**
 * 站内通知服务
 */
public interface NotificationService {

    /** 给单个用户发送一条通知 */
    void notify(Long userId, String type, String title, String content, String link);

    /** 给拥有某个权限的所有工作人员发通知（可排除触发人自己） */
    void notifyPermission(String permissionCode, Long excludeUserId,
                          String type, String title, String content, String link);

    PageResult<NotificationVO> page(int page, int size, String type, Boolean unreadOnly);

    long unreadCount();

    void markRead(Long id);

    void markAllRead();
}