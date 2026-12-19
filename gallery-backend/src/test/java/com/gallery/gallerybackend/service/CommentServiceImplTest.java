package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.CommentRequest;
import com.gallery.gallerybackend.dto.CommentVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.entity.Comment;
import com.gallery.gallerybackend.entity.Work;
import com.gallery.gallerybackend.mapper.CommentMapper;
import com.gallery.gallerybackend.mapper.WorkMapper;
import com.gallery.gallerybackend.security.LoginUser;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.impl.CommentServiceImpl;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 评论业务单元测试
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CommentServiceImplTest {

    @Mock
    private CommentMapper commentMapper;

    @Mock
    private WorkMapper workMapper;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private CommentServiceImpl commentService;

    private Work buildWork(Long id) {
        Work work = new Work();
        work.setId(id);
        work.setTitle("午后窗边");
        return work;
    }

    private Comment buildComment(Long id, Long userId) {
        Comment comment = new Comment();
        comment.setId(id);
        comment.setWorkId(1L);
        comment.setUserId(userId);
        comment.setContent("画得真好");
        return comment;
    }

    private LoginUser buildUser(Long userId, String... permissions) {
        return new LoginUser(userId, "u" + userId, "昵称" + userId, "user",
                List.of("user"), List.of(permissions));
    }

    @Test
    @DisplayName("新增评论：纯空格内容被拒绝，不写库")
    void createRejectsBlankContent() {
        CommentRequest request = new CommentRequest();
        request.setContent("    ");

        BusinessException ex = assertThrows(BusinessException.class,
                () -> commentService.create(1L, request));

        assertTrue(ex.getMessage().contains("不能为空"));
        verify(commentMapper, never()).insert(any(Comment.class));
    }

    @Test
    @DisplayName("新增评论：正常内容落库并回传主键")
    void createInsertsComment() {
        when(workMapper.selectById(1L)).thenReturn(buildWork(1L));
        when(commentMapper.insert(any(Comment.class))).thenAnswer(invocation -> {
            Comment comment = invocation.getArgument(0);
            comment.setId(21L);
            return 1;
        });

        CommentRequest request = new CommentRequest();
        request.setContent("  画得真好  ");

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(7L);

            Long id = commentService.create(1L, request);

            assertEquals(21L, id);
        }
        verify(commentMapper).insert(any(Comment.class));
    }

    @Test
    @DisplayName("删除评论：普通用户删他人评论被拒绝（403）")
    void deleteRejectsOtherUserComment() {
        when(commentMapper.selectById(9L)).thenReturn(buildComment(9L, 2L));

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUser).thenReturn(buildUser(1L, "comment:create"));

            BusinessException ex = assertThrows(BusinessException.class,
                    () -> commentService.delete(9L));

            assertTrue(ex.getMessage().contains("权限"));
            assertEquals(ResultCode.FORBIDDEN.getCode(), ex.getCode());
        }
        verify(commentMapper, never()).deleteById(anyLong());
    }

    @Test
    @DisplayName("删除评论：作者本人可以删自己的评论")
    void deleteAllowsAuthor() {
        when(commentMapper.selectById(9L)).thenReturn(buildComment(9L, 2L));

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUser).thenReturn(buildUser(2L, "comment:create"));

            commentService.delete(9L);
        }
        verify(commentMapper).deleteById(9L);
        verifyNoInteractions(notificationService);
    }

    @Test
    @DisplayName("删除评论：管理员凭 comment:delete 可删任意评论")
    void deleteAllowsAdmin() {
        when(commentMapper.selectById(9L)).thenReturn(buildComment(9L, 2L));

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUser)
                    .thenReturn(buildUser(3L, "comment:create", "comment:delete"));

            commentService.delete(9L);
        }
        verify(commentMapper).deleteById(9L);
        // 被工作人员删除时通知评论作者
        verify(notificationService).notify(eq(2L), eq("system"), eq("你的评论已被删除"),
                contains("画得真好"), eq("/works/1"));
    }

    @Test
    @DisplayName("评论分页：total 取自 count，页码规格化")
    void pageReturnsCorrectTotal() {
        when(workMapper.selectById(1L)).thenReturn(buildWork(1L));
        CommentVO vo = new CommentVO();
        vo.setId(1L);
        vo.setNickname("访客小林");
        when(commentMapper.selectPageByWorkId(anyLong(), any(), anyInt(), anyInt())).thenReturn(List.of(vo));
        when(commentMapper.countByWorkId(1L)).thenReturn(23);

        PageResult<CommentVO> result = commentService.page(1L, 0, 0);

        assertEquals(23, result.getTotal());
        assertEquals(1, result.getPage());
        assertEquals(10, result.getSize());
        assertEquals("访客小林", result.getList().get(0).getNickname());
    }

    @Test
    @DisplayName("评论查询：作品不存在时抛 NOT_FOUND")
    void pageThrowsWhenWorkMissing() {
        when(workMapper.selectById(88L)).thenReturn(null);

        BusinessException ex = assertThrows(BusinessException.class,
                () -> commentService.page(88L, 1, 10));

        assertTrue(ex.getMessage().contains("作品不存在"));
    }

    @Test
    @DisplayName("新增评价：评分越界（6 星）被拒绝")
    void createRejectsInvalidRating() {
        CommentRequest request = new CommentRequest();
        request.setContent("还行");
        request.setRating(6);

        assertThrows(BusinessException.class, () -> commentService.create(1L, request));
        verify(commentMapper, never()).insert(any(Comment.class));
    }

    @Test
    @DisplayName("点赞评论：重复点赞幂等，不重复计数")
    void likeIsIdempotent() {
        when(commentMapper.selectById(9L)).thenReturn(buildComment(9L, 2L));
        when(commentMapper.countLike(9L, 1L)).thenReturn(1);

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(1L);
            commentService.like(9L);
        }
        verify(commentMapper, never()).insertLike(anyLong(), anyLong());
        verify(commentMapper, never()).increaseLikeCount(anyLong());
    }
}
