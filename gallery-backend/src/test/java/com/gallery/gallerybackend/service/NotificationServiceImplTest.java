package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.dto.NotificationVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.entity.Notification;
import com.gallery.gallerybackend.mapper.NotificationMapper;
import com.gallery.gallerybackend.security.LoginUser;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.impl.NotificationServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 通知中心单元测试：发送、按权限群发、未读数、本人已读校验
 */
@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationMapper notificationMapper;

    @InjectMocks
    private NotificationServiceImpl notificationService;

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    private void loginAs(Long userId) {
        LoginUser principal = new LoginUser(userId, "user01", "小林", "user", List.of("user"), List.of());
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of()));
    }

    @Test
    @DisplayName("发送通知：标题/内容截断后写入，默认未读")
    void notifyTruncatesAndInserts() {
        String longTitle = "标".repeat(120);
        String longContent = "内".repeat(600);

        notificationService.notify(4L, "message", longTitle, longContent, "/messages?conv=1");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationMapper).insert(captor.capture());
        Notification saved = captor.getValue();
        assertEquals(4L, saved.getUserId());
        assertEquals("message", saved.getType());
        assertEquals(100, saved.getTitle().length());
        assertEquals(500, saved.getContent().length());
        assertEquals("/messages?conv=1", saved.getLink());
    }

    @Test
    @DisplayName("按权限群发：排除触发人自己")
    void notifyPermissionExcludesTrigger() {
        when(notificationMapper.selectUserIdsByPermission("report:list")).thenReturn(List.of(1L, 2L, 4L));

        notificationService.notifyPermission("report:list", 4L, "report", "新的举报待处理", "内容", "/admin/reports");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationMapper, Mockito.times(2)).insert(captor.capture());
        List<Long> receivers = captor.getAllValues().stream().map(Notification::getUserId).toList();
        assertTrue(receivers.containsAll(List.of(1L, 2L)));
        assertTrue(!receivers.contains(4L));
    }

    @Test
    @DisplayName("通知列表：未读角标按当前用户统计")
    void unreadCountUsesCurrentUser() {
        try (MockedStatic<SecurityUtils> mocked = Mockito.mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(4L);
            when(notificationMapper.countUnread(4L)).thenReturn(3L);

            assertEquals(3L, notificationService.unreadCount());
            verify(notificationMapper).countUnread(4L);
        }
    }

    @Test
    @DisplayName("分页查询：限制分页大小并透传类型/未读筛选")
    void pageNormalizesParams() {
        PageResult<NotificationVO> expected = PageResult.of(List.of(), 0, 1, 100);
        try (MockedStatic<SecurityUtils> mocked = Mockito.mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(4L);
            when(notificationMapper.selectPage(4L, "order", true, 0, 100)).thenReturn(List.of());
            when(notificationMapper.countPage(4L, "order", true)).thenReturn(0);

            PageResult<NotificationVO> result = notificationService.page(0, 999, " order ", true);

            assertEquals(1, result.getPage());
            assertEquals(100, result.getSize());
            verify(notificationMapper).selectPage(4L, "order", true, 0, 100);
        }
    }

    @Test
    @DisplayName("标记已读：不是自己的通知返回不存在")
    void markReadRejectsOtherUsersNotification() {
        try (MockedStatic<SecurityUtils> mocked = Mockito.mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(4L);
            when(notificationMapper.markRead(99L, 4L)).thenReturn(0);

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> notificationService.markRead(99L));
            assertEquals(404, ex.getCode());
        }
    }

    @Test
    @DisplayName("全部已读：只更新当前用户自己的未读通知")
    void markAllReadOnlyCurrentUser() {
        try (MockedStatic<SecurityUtils> mocked = Mockito.mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(4L);

            notificationService.markAllRead();

            verify(notificationMapper).markAllRead(4L);
            verify(notificationMapper, never()).markRead(any(), any());
        }
    }
}