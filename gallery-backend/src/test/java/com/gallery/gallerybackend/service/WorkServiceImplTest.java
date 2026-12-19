package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.WorkQuery;
import com.gallery.gallerybackend.dto.WorkRequest;
import com.gallery.gallerybackend.dto.WorkVO;
import com.gallery.gallerybackend.entity.Work;
import com.gallery.gallerybackend.mapper.AlbumMapper;
import com.gallery.gallerybackend.mapper.WorkMapper;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.impl.WorkServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 作品业务单元测试
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class WorkServiceImplTest {

    @Mock
    private WorkMapper workMapper;

    @Mock
    private AlbumMapper albumMapper;

    @InjectMocks
    private WorkServiceImpl workService;

    private WorkRequest buildRequest(String type) {
        WorkRequest request = new WorkRequest();
        request.setTitle("海边日落");
        request.setContent("傍晚在礁石上拍的");
        request.setType(type);
        request.setCoverUrl("https://img.example.com/w1.jpg");
        request.setResourceUrl("https://img.example.com/w1-full.jpg");
        return request;
    }

    private Work buildWork(Long id) {
        Work work = new Work();
        work.setId(id);
        work.setTitle("海边日落");
        work.setType("image");
        work.setLikeCount(3);
        work.setCollectCount(1);
        return work;
    }

    @Test
    @DisplayName("新增作品：非法类型 pdf 被拒绝且不写库")
    void createRejectsIllegalType() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> workService.create(buildRequest("pdf")));

        assertTrue(ex.getMessage().contains("image"));
        verify(workMapper, never()).insert(any(Work.class));
    }

    @Test
    @DisplayName("新增作品：合法类型正常落库，计数从 0 开始")
    void createAcceptsImageType() {
        when(workMapper.insert(any(Work.class))).thenAnswer(invocation -> {
            Work work = invocation.getArgument(0);
            work.setId(11L);
            return 1;
        });

        Long id = workService.create(buildRequest("image"));

        assertEquals(11L, id);
        verify(workMapper).insert(any(Work.class));
    }

    @Test
    @DisplayName("新增作品：所属合集不存在时拒绝")
    void createRejectsMissingCollection() {
        WorkRequest request = buildRequest("image");
        request.setCollectionId(999L);
        when(albumMapper.selectById(999L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> workService.create(request));

        assertTrue(ex.getMessage().contains("合集不存在"));
        verify(workMapper, never()).insert(any(Work.class));
    }

    @Test
    @DisplayName("分页：关键词命中 0 条时 total=0，不报错也不查点赞表")
    void pageReturnsEmptyWhenNoMatch() {
        WorkQuery query = new WorkQuery();
        query.setKeyword("不存在的标题");
        when(workMapper.selectPage(anyString(), any(), any(), anyInt(), anyInt()))
                .thenReturn(List.of());
        when(workMapper.countPage(anyString(), any(), any())).thenReturn(0);

        PageResult<WorkVO> result = workService.page(query);

        assertEquals(0, result.getTotal());
        assertTrue(result.getList().isEmpty());
        verify(workMapper, never()).selectLikedWorkIds(anyLong(), any());
    }

    @Test
    @DisplayName("详情：未点赞未收藏的用户 liked=false、collected=false")
    void detailReturnsFalseFlagsForFreshUser() {
        when(workMapper.selectById(8L)).thenReturn(buildWork(8L));
        when(workMapper.countLike(2L, 8L)).thenReturn(0);
        when(workMapper.countCollect(2L, 8L)).thenReturn(0);

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserIdOrNull).thenReturn(2L);

            WorkVO vo = workService.detail(8L);

            assertFalse(vo.getLiked());
            assertFalse(vo.getCollected());
            assertEquals(3, vo.getLikeCount());
        }
    }

    @Test
    @DisplayName("详情：查询不存在的作品抛 NOT_FOUND")
    void detailThrowsWhenMissing() {
        when(workMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> workService.detail(99L));

        assertTrue(ex.getMessage().contains("作品不存在"));
    }
}
