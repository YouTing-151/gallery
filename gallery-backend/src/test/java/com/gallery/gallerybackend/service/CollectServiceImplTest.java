package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.WorkVO;
import com.gallery.gallerybackend.entity.Album;
import com.gallery.gallerybackend.entity.UserCollect;
import com.gallery.gallerybackend.entity.Work;
import com.gallery.gallerybackend.mapper.AlbumMapper;
import com.gallery.gallerybackend.mapper.UserCollectMapper;
import com.gallery.gallerybackend.mapper.WorkMapper;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.impl.CollectServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 收藏业务单元测试
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CollectServiceImplTest {

    @Mock
    private UserCollectMapper userCollectMapper;

    @Mock
    private WorkMapper workMapper;

    @Mock
    private AlbumMapper albumMapper;

    @InjectMocks
    private CollectServiceImpl collectService;

    private Work buildWork(Long id, Long collectionId, int collectCount) {
        Work work = new Work();
        work.setId(id);
        work.setTitle("午后窗边");
        work.setType("image");
        work.setCollectionId(collectionId);
        work.setCollectCount(collectCount);
        work.setLikeCount(0);
        return work;
    }

    @Test
    @DisplayName("重复收藏：已收藏过直接返回，不加计数")
    void collectTwiceIncrementsOnlyOnce() {
        when(workMapper.selectById(1L)).thenReturn(buildWork(1L, null, 5));
        when(userCollectMapper.countByUserAndWork(1L, 1L)).thenReturn(1);

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(1L);

            collectService.collect(1L);
            collectService.collect(1L);
        }

        verify(userCollectMapper, never()).insert(any(UserCollect.class));
        verify(workMapper, never()).increaseCollectCount(anyLong());
    }

    @Test
    @DisplayName("首次收藏：插入记录并把收藏数 +1")
    void collectInsertsAndIncreases() {
        when(workMapper.selectById(1L)).thenReturn(buildWork(1L, null, 5));
        when(userCollectMapper.countByUserAndWork(1L, 1L)).thenReturn(0);
        when(userCollectMapper.insert(any(UserCollect.class))).thenReturn(1);

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(1L);

            collectService.collect(1L);
        }

        verify(userCollectMapper).insert(any(UserCollect.class));
        verify(workMapper).increaseCollectCount(1L);
    }

    @Test
    @DisplayName("并发重复收藏：唯一键冲突被兜底，不报 500 也不加计数")
    void collectSwallowsDuplicateKey() {
        when(workMapper.selectById(1L)).thenReturn(buildWork(1L, null, 5));
        when(userCollectMapper.countByUserAndWork(1L, 1L)).thenReturn(0);
        when(userCollectMapper.insert(any(UserCollect.class)))
                .thenThrow(new DuplicateKeyException("uk_user_work duplicate"));

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(1L);

            collectService.collect(1L);
        }

        verify(workMapper, never()).increaseCollectCount(anyLong());
    }

    @Test
    @DisplayName("取消收藏：删到记录才减计数；没收藏过时不动计数")
    void uncollectIsIdempotent() {
        when(userCollectMapper.deleteByUserAndWork(1L, 1L)).thenReturn(1);
        when(userCollectMapper.deleteByUserAndWork(1L, 2L)).thenReturn(0);

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(1L);

            collectService.uncollect(1L);
            collectService.uncollect(2L);
        }

        verify(workMapper).decreaseCollectCount(1L);
        verify(workMapper, never()).decreaseCollectCount(2L);
    }

    @Test
    @DisplayName("我的收藏：返回列表并补合集名与点赞状态")
    void myCollectedFillsExtraFields() {
        Work work = buildWork(3L, 2L, 7);
        when(workMapper.selectCollectedWorks(1L)).thenReturn(List.of(work));
        when(workMapper.selectLikedWorkIds(anyLong(), any())).thenReturn(List.of(3L));
        Album album = new Album();
        album.setId(2L);
        album.setName("插画集");
        when(albumMapper.selectAll()).thenReturn(List.of(album));

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(1L);

            List<WorkVO> list = collectService.myCollected();

            assertEquals(1, list.size());
            assertEquals("插画集", list.get(0).getCollectionName());
            assertTrue(list.get(0).getLiked());
            assertTrue(list.get(0).getCollected());
            assertEquals(7, list.get(0).getCollectCount());
        }
    }

    @Test
    @DisplayName("我的收藏为空时返回空列表，不做额外查询")
    void myCollectedReturnsEmpty() {
        when(workMapper.selectCollectedWorks(1L)).thenReturn(List.of());

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(1L);

            List<WorkVO> list = collectService.myCollected();

            assertTrue(list.isEmpty());
            verify(workMapper, never()).selectLikedWorkIds(anyLong(), any());
        }
    }
}
