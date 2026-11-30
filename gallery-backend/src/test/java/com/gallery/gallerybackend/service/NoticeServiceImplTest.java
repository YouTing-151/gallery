package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.dto.NoticeQuery;
import com.gallery.gallerybackend.dto.NoticeRequest;
import com.gallery.gallerybackend.dto.NoticeVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.entity.Notice;
import com.gallery.gallerybackend.mapper.NoticeMapper;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.impl.NoticeServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 站点通知单元测试
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NoticeServiceImplTest {

    @Mock
    private NoticeMapper noticeMapper;

    @InjectMocks
    private NoticeServiceImpl noticeService;

    private NoticeRequest request() {
        NoticeRequest request = new NoticeRequest();
        request.setTitle("站点维护通知");
        request.setContent("本周日凌晨 1:00-3:00 停机维护，期间无法下单。");
        return request;
    }

    @Test
    @DisplayName("发布通知：记录发布人 id 并回填主键")
    void createBindsPublisher() {
        try (MockedStatic<SecurityUtils> utils = Mockito.mockStatic(SecurityUtils.class)) {
            utils.when(SecurityUtils::currentUserId).thenReturn(2L);
            when(noticeMapper.insert(any(Notice.class))).thenAnswer(invocation -> {
                Notice notice = invocation.getArgument(0);
                notice.setId(41L);
                return 1;
            });

            Long id = noticeService.create(request());

            assertEquals(41L, id);
            ArgumentCaptor<Notice> captor = ArgumentCaptor.forClass(Notice.class);
            verify(noticeMapper).insert(captor.capture());
            assertEquals(2L, captor.getValue().getAdminId());
            assertEquals("站点维护通知", captor.getValue().getTitle());
        }
    }

    @Test
    @DisplayName("删除不存在的通知：抛业务异常，不执行删除")
    void deleteMissingNoticeThrows() {
        when(noticeMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> noticeService.delete(99L));

        assertTrue(ex.getMessage().contains("通知不存在"));
        verify(noticeMapper, never()).deleteById(any());
    }

    @Test
    @DisplayName("删除通知：先校验存在再删除")
    void deleteExistingNotice() {
        Notice notice = new Notice();
        notice.setId(7L);
        when(noticeMapper.selectById(7L)).thenReturn(notice);

        noticeService.delete(7L);

        verify(noticeMapper).deleteById(7L);
    }

    @Test
    @DisplayName("通知分页：total 与列表长度正确")
    void pageReturnsTotal() {
        NoticeQuery query = new NoticeQuery();
        Notice notice = new Notice();
        notice.setId(1L);
        notice.setTitle("站点维护通知");
        when(noticeMapper.selectPage(null, 0, 10)).thenReturn(List.of(notice));
        when(noticeMapper.countPage(null)).thenReturn(3);

        PageResult<NoticeVO> result = noticeService.page(query);

        assertEquals(3, result.getTotal());
        assertEquals(1, result.getList().size());
        assertEquals("站点维护通知", result.getList().get(0).getTitle());
    }

    @Test
    @DisplayName("关键词查询：透传给 Mapper")
    void pagePassesKeyword() {
        NoticeQuery query = new NoticeQuery();
        query.setKeyword("维护");
        when(noticeMapper.selectPage("维护", 0, 10)).thenReturn(List.of());
        when(noticeMapper.countPage("维护")).thenReturn(0);

        PageResult<NoticeVO> result = noticeService.page(query);

        assertEquals(0, result.getTotal());
    }
}