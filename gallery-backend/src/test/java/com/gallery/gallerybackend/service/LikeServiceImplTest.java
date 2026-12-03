package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.entity.UserLike;
import com.gallery.gallerybackend.entity.Work;
import com.gallery.gallerybackend.mapper.UserLikeMapper;
import com.gallery.gallerybackend.mapper.WorkMapper;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.impl.LikeServiceImpl;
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

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 点赞业务单元测试
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LikeServiceImplTest {

    @Mock
    private UserLikeMapper userLikeMapper;

    @Mock
    private WorkMapper workMapper;

    @InjectMocks
    private LikeServiceImpl likeService;

    private Work buildWork(Long id) {
        Work work = new Work();
        work.setId(id);
        work.setLikeCount(12);
        return work;
    }

    @Test
    @DisplayName("重复点赞：已点过直接返回，不重复插入也不再加计数")
    void likeTwiceIncrementsOnlyOnce() {
        when(workMapper.selectById(1L)).thenReturn(buildWork(1L));
        when(userLikeMapper.countByUserAndWork(1L, 1L)).thenReturn(1);

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(1L);

            likeService.like(1L);
            likeService.like(1L);
        }

        verify(userLikeMapper, never()).insert(any(UserLike.class));
        verify(workMapper, never()).increaseLikeCount(anyLong());
    }

    @Test
    @DisplayName("首次点赞：插入记录并把点赞数 +1")
    void likeInsertsAndIncreases() {
        when(workMapper.selectById(1L)).thenReturn(buildWork(1L));
        when(userLikeMapper.countByUserAndWork(1L, 1L)).thenReturn(0);
        when(userLikeMapper.insert(any(UserLike.class))).thenReturn(1);

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(1L);

            likeService.like(1L);
        }

        verify(userLikeMapper).insert(any(UserLike.class));
        verify(workMapper).increaseLikeCount(1L);
    }

    @Test
    @DisplayName("并发重复点赞：唯一键冲突被兜底捕获，不报 500 也不加计数")
    void likeSwallowsDuplicateKey() {
        when(workMapper.selectById(1L)).thenReturn(buildWork(1L));
        when(userLikeMapper.countByUserAndWork(1L, 1L)).thenReturn(0);
        when(userLikeMapper.insert(any(UserLike.class)))
                .thenThrow(new DuplicateKeyException("uk_user_work duplicate"));

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(1L);

            likeService.like(1L);
        }

        verify(workMapper, never()).increaseLikeCount(anyLong());
    }

    @Test
    @DisplayName("取消点赞：删到记录才减计数，减计数用 GREATEST 不会变负")
    void unlikeDecreasesOnlyWhenDeleted() {
        when(userLikeMapper.deleteByUserAndWork(1L, 1L)).thenReturn(1);

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(1L);

            likeService.unlike(1L);
        }

        verify(workMapper).decreaseLikeCount(1L);
    }

    @Test
    @DisplayName("未点赞却取消：幂等返回成功，不动计数")
    void unlikeIsIdempotentWhenNothingDeleted() {
        when(userLikeMapper.deleteByUserAndWork(1L, 2L)).thenReturn(0);

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(1L);

            likeService.unlike(2L);
        }

        verify(workMapper, never()).decreaseLikeCount(anyLong());
    }

    @Test
    @DisplayName("点赞不存在的作品：抛 NOT_FOUND，不写任何表")
    void likeThrowsWhenWorkMissing() {
        when(workMapper.selectById(99L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class, () -> likeService.like(99L));

        assertTrue(ex.getMessage().contains("作品不存在"));
        verify(userLikeMapper, never()).insert(any(UserLike.class));
    }
}
