package com.gallery.gallerybackend.service.impl;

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
import com.gallery.gallerybackend.service.CommentService;
import com.gallery.gallerybackend.service.NotificationService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 评论业务实现：空白内容校验、1-5 星评分、评论点赞、作者本人与管理员两种删除路径
 */
@Service
public class CommentServiceImpl implements CommentService {

    private static final String DELETE_PERMISSION = "comment:delete";

    private static final int DEFAULT_RATING = 5;

    private final CommentMapper commentMapper;

    private final WorkMapper workMapper;

    private final NotificationService notificationService;

    public CommentServiceImpl(CommentMapper commentMapper, WorkMapper workMapper,
                              NotificationService notificationService) {
        this.commentMapper = commentMapper;
        this.workMapper = workMapper;
        this.notificationService = notificationService;
    }

    @Override
    public PageResult<CommentVO> page(Long workId, int page, int size) {
        int pageNo = Math.max(page, 1);
        int pageSize = size <= 0 ? 10 : Math.min(size, 100);
        if (workMapper.selectById(workId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "作品不存在");
        }
        // 游客没有登录态，userId 为 null，SQL 里 liked 恒为 false
        Long currentUserId = SecurityUtils.currentUserIdOrNull();
        List<CommentVO> list = commentMapper.selectPageByWorkId(workId, currentUserId,
                (pageNo - 1) * pageSize, pageSize);
        int total = commentMapper.countByWorkId(workId);
        return PageResult.of(list, total, pageNo, pageSize);
    }

    @Override
    @Transactional
    public Long create(Long workId, CommentRequest request) {
        String content = request.getContent() == null ? "" : request.getContent().trim();
        if (content.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "评论内容不能为空");
        }
        Integer rating = request.getRating() == null ? DEFAULT_RATING : request.getRating();
        if (rating < 1 || rating > 5) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "评分需在 1-5 星之间");
        }
        if (workMapper.selectById(workId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "作品不存在");
        }
        Comment comment = new Comment();
        comment.setWorkId(workId);
        comment.setUserId(SecurityUtils.currentUserId());
        comment.setContent(content);
        comment.setRating(rating);
        commentMapper.insert(comment);
        return comment.getId();
    }

    @Override
    @Transactional
    public void delete(Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "评论不存在");
        }
        LoginUser currentUser = SecurityUtils.currentUser();
        boolean isAuthor = comment.getUserId() != null
                && comment.getUserId().equals(currentUser.getUserId());
        boolean canDeleteAny = currentUser.getPermissions() != null
                && currentUser.getPermissions().contains(DELETE_PERMISSION);
        if (!isAuthor && !canDeleteAny) {
            throw new BusinessException(ResultCode.FORBIDDEN, "没有操作权限");
        }
        commentMapper.deleteLikesByCommentId(commentId);
        commentMapper.deleteById(commentId);
        if (!isAuthor) {
            notifyCommentDeleted(comment);
        }
    }

    /** 评论被工作人员删除时，通知评论作者 */
    private void notifyCommentDeleted(Comment comment) {
        Long authorId = comment.getUserId();
        if (authorId == null) {
            return;
        }
        String workName = "该作品";
        String link = null;
        if (comment.getWorkId() != null) {
            Work work = workMapper.selectById(comment.getWorkId());
            if (work != null && work.getTitle() != null && !work.getTitle().isBlank()) {
                workName = "《" + work.getTitle().trim() + "》";
            }
            link = "/works/" + comment.getWorkId();
        }
        String excerpt = comment.getContent() == null ? "" : comment.getContent().trim().replaceAll("\\s+", " ");
        if (excerpt.length() > 60) {
            excerpt = excerpt.substring(0, 60) + "…";
        }
        String content = "你在作品" + workName + "下发布的评论"
                + (excerpt.isEmpty() ? "" : "「" + excerpt + "」") + "已被工作人员删除。";
        notificationService.notify(authorId, "system", "你的评论已被删除", content, link);
    }

    @Override
    @Transactional
    public void like(Long commentId) {
        if (commentMapper.selectById(commentId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "评论不存在");
        }
        Long userId = SecurityUtils.currentUserId();
        // 已点过赞直接返回，保证幂等不重复计数
        if (commentMapper.countLike(commentId, userId) > 0) {
            return;
        }
        commentMapper.insertLike(commentId, userId);
        commentMapper.increaseLikeCount(commentId);
    }

    @Override
    @Transactional
    public void unlike(Long commentId) {
        Long userId = SecurityUtils.currentUserId();
        if (commentMapper.deleteLike(commentId, userId) > 0) {
            commentMapper.decreaseLikeCount(commentId);
        }
    }
}