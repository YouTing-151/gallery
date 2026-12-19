package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.NotificationVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.entity.Notification;
import com.gallery.gallerybackend.mapper.NotificationMapper;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 站内通知实现：当前用户只能查看/操作自己的通知
 */
@Service
public class NotificationServiceImpl implements NotificationService {

    private static final int MAX_TITLE = 100;

    private static final int MAX_CONTENT = 500;

    private static final int MAX_LINK = 255;

    private final NotificationMapper notificationMapper;

    public NotificationServiceImpl(NotificationMapper notificationMapper) {
        this.notificationMapper = notificationMapper;
    }

    @Override
    public void notify(Long userId, String type, String title, String content, String link) {
        if (userId == null) {
            return;
        }
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setType(trimTo(type, 20, "system"));
        notification.setTitle(trimTo(title, MAX_TITLE, "新通知"));
        notification.setContent(trimTo(content, MAX_CONTENT, ""));
        notification.setLink(link == null || link.isBlank() ? null : trimTo(link, MAX_LINK, null));
        notificationMapper.insert(notification);
    }

    @Override
    public void notifyPermission(String permissionCode, Long excludeUserId,
                                 String type, String title, String content, String link) {
        List<Long> userIds = notificationMapper.selectUserIdsByPermission(permissionCode);
        if (userIds == null) {
            return;
        }
        for (Long userId : userIds) {
            if (userId != null && !userId.equals(excludeUserId)) {
                notify(userId, type, title, content, link);
            }
        }
    }

    @Override
    public PageResult<NotificationVO> page(int page, int size, String type, Boolean unreadOnly) {
        Long userId = SecurityUtils.currentUserId();
        int pageNo = Math.max(page, 1);
        int pageSize = size <= 0 ? 20 : Math.min(size, 100);
        List<NotificationVO> list = notificationMapper.selectPage(userId,
                type == null ? null : type.trim(), unreadOnly,
                (pageNo - 1) * pageSize, pageSize);
        int total = notificationMapper.countPage(userId,
                type == null ? null : type.trim(), unreadOnly);
        return PageResult.of(list, total, pageNo, pageSize);
    }

    @Override
    public long unreadCount() {
        return notificationMapper.countUnread(SecurityUtils.currentUserId());
    }

    @Override
    @Transactional
    public void markRead(Long id) {
        int rows = notificationMapper.markRead(id, SecurityUtils.currentUserId());
        if (rows == 0) {
            throw new BusinessException(ResultCode.NOT_FOUND, "通知不存在");
        }
    }

    @Override
    @Transactional
    public void markAllRead() {
        notificationMapper.markAllRead(SecurityUtils.currentUserId());
    }

    private String trimTo(String value, int max, String fallback) {
        if (value == null) {
            return fallback;
        }
        String text = value.trim();
        if (text.isEmpty()) {
            return fallback;
        }
        return text.length() > max ? text.substring(0, max) : text;
    }
}