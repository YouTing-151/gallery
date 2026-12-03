package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.CommentRequest;
import com.gallery.gallerybackend.dto.CommentVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.entity.Comment;
import com.gallery.gallerybackend.mapper.CommentMapper;
import com.gallery.gallerybackend.mapper.WorkMapper;
import com.gallery.gallerybackend.security.LoginUser;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.CommentService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 评论业务实现：空白内容校验、作者本人与管理员两种删除路径
 */
@Service
public class CommentServiceImpl implements CommentService {

    private static final String DELETE_PERMISSION = "comment:delete";

    private final CommentMapper commentMapper;

    private final WorkMapper workMapper;

    public CommentServiceImpl(CommentMapper commentMapper, WorkMapper workMapper) {
        this.commentMapper = commentMapper;
        this.workMapper = workMapper;
    }

    @Override
    public PageResult<CommentVO> page(Long workId, int page, int size) {
        int pageNo = Math.max(page, 1);
        int pageSize = size <= 0 ? 10 : Math.min(size, 100);
        if (workMapper.selectById(workId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "作品不存在");
        }
        List<CommentVO> list = commentMapper.selectPageByWorkId(workId,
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
        if (workMapper.selectById(workId) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "作品不存在");
        }
        Comment comment = new Comment();
        comment.setWorkId(workId);
        comment.setUserId(SecurityUtils.currentUserId());
        comment.setContent(content);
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
        commentMapper.deleteById(commentId);
    }
}
