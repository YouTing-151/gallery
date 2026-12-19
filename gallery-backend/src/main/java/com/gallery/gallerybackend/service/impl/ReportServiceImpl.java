package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.ReportHandleRequest;
import com.gallery.gallerybackend.dto.ReportQuery;
import com.gallery.gallerybackend.dto.ReportRequest;
import com.gallery.gallerybackend.dto.ReportVO;
import com.gallery.gallerybackend.entity.Comment;
import com.gallery.gallerybackend.entity.Report;
import com.gallery.gallerybackend.entity.User;
import com.gallery.gallerybackend.mapper.CommentMapper;
import com.gallery.gallerybackend.mapper.ReportMapper;
import com.gallery.gallerybackend.mapper.UserMapper;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.ReportService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * 举报业务实现
 */
@Service
public class ReportServiceImpl implements ReportService {

    private static final String TYPE_COMMENT = "comment";

    private static final String TYPE_USER = "user";

    private static final String STATUS_PENDING = "pending";

    private static final String STATUS_RESOLVED = "resolved";

    private static final String STATUS_REJECTED = "rejected";

    private static final Set<String> STAFF_ROLES = Set.of("blogger", "admin", "service");

    private final ReportMapper reportMapper;

    private final CommentMapper commentMapper;

    private final UserMapper userMapper;

    public ReportServiceImpl(ReportMapper reportMapper, CommentMapper commentMapper, UserMapper userMapper) {
        this.reportMapper = reportMapper;
        this.commentMapper = commentMapper;
        this.userMapper = userMapper;
    }

    @Override
    @Transactional
    public Long create(ReportRequest request) {
        Long reporterId = SecurityUtils.currentUserId();
        String targetType = request.getTargetType() == null ? "" : request.getTargetType().trim();
        if (!TYPE_COMMENT.equals(targetType) && !TYPE_USER.equals(targetType)) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "举报类型只能是评论或用户");
        }
        String reason = request.getReason() == null ? "" : request.getReason().trim();
        if (reason.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "请选择举报原因");
        }
        String detail = request.getDetail() == null ? null : request.getDetail().trim();
        if (detail != null && detail.isEmpty()) {
            detail = null;
        }

        if (TYPE_COMMENT.equals(targetType)) {
            Comment comment = commentMapper.selectById(request.getTargetId());
            if (comment == null) {
                throw new BusinessException(ResultCode.NOT_FOUND, "被举报的评论不存在");
            }
            if (reporterId.equals(comment.getUserId())) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "不能举报自己的评论");
            }
        } else {
            User target = userMapper.selectById(request.getTargetId());
            if (target == null) {
                throw new BusinessException(ResultCode.NOT_FOUND, "被举报的用户不存在");
            }
            if (reporterId.equals(target.getId())) {
                throw new BusinessException(ResultCode.PARAM_ERROR, "不能举报自己");
            }
        }

        if (reportMapper.countPending(reporterId, targetType, request.getTargetId()) > 0) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "你已举报过该对象，请等待处理");
        }

        Report report = new Report();
        report.setReporterId(reporterId);
        report.setTargetType(targetType);
        report.setTargetId(request.getTargetId());
        report.setReason(reason);
        report.setDetail(detail);
        reportMapper.insert(report);
        return report.getId();
    }

    @Override
    public PageResult<ReportVO> page(ReportQuery query) {
        ReportQuery q = query == null ? new ReportQuery() : query;
        int pageNo = Math.max(q.getPage(), 1);
        int pageSize = q.getSize() <= 0 ? 10 : Math.min(q.getSize(), 100);
        List<ReportVO> list = reportMapper.selectPage(q, (pageNo - 1) * pageSize, pageSize);
        int total = reportMapper.countPage(q);
        return PageResult.of(list, total, pageNo, pageSize);
    }

    @Override
    @Transactional
    public void handle(Long reportId, ReportHandleRequest request) {
        Report report = reportMapper.selectById(reportId);
        if (report == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "举报不存在");
        }
        if (!STATUS_PENDING.equals(report.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "该举报已处理，请勿重复操作");
        }
        String action = request.getAction() == null ? "" : request.getAction().trim();
        Long handlerId = SecurityUtils.currentUserId();
        String note = request.getNote() == null ? null : request.getNote().trim();
        if (note != null && note.isEmpty()) {
            note = null;
        }

        String status;
        switch (action) {
            case "delete_comment" -> {
                if (!TYPE_COMMENT.equals(report.getTargetType())) {
                    throw new BusinessException(ResultCode.PARAM_ERROR, "该举报不是针对评论的，无法删除评论");
                }
                // 评论可能已被作者或其他人先删掉，这里不报错，直接视为处理完成
                commentMapper.deleteLikesByCommentId(report.getTargetId());
                commentMapper.deleteById(report.getTargetId());
                status = STATUS_RESOLVED;
                if (note == null) {
                    note = "已删除违规评论";
                }
            }
            case "ban_user" -> {
                Long targetUserId = resolveUserId(report);
                if (targetUserId == null) {
                    throw new BusinessException(ResultCode.NOT_FOUND, "被举报用户不存在");
                }
                User target = userMapper.selectById(targetUserId);
                if (target == null) {
                    throw new BusinessException(ResultCode.NOT_FOUND, "被举报用户不存在");
                }
                if (targetUserId.equals(handlerId)) {
                    throw new BusinessException(ResultCode.PARAM_ERROR, "不能封禁自己");
                }
                if (STAFF_ROLES.contains(target.getRole())) {
                    throw new BusinessException(ResultCode.PARAM_ERROR, "不能封禁博主/管理员/客服账号");
                }
                userMapper.updateStatus(targetUserId, 0);
                status = STATUS_RESOLVED;
                if (note == null) {
                    note = "已封禁违规用户";
                }
            }
            case "ignore" -> {
                status = STATUS_REJECTED;
                if (note == null) {
                    note = "举报不成立，已驳回";
                }
            }
            default -> throw new BusinessException(ResultCode.PARAM_ERROR, "不支持的处理动作");
        }
        reportMapper.updateHandle(reportId, status, handlerId, note, LocalDateTime.now());
    }

    /** 找到举报指向的具体用户：举报用户就是 targetId；举报评论则是评论作者 */
    private Long resolveUserId(Report report) {
        if (TYPE_USER.equals(report.getTargetType())) {
            return report.getTargetId();
        }
        Comment comment = commentMapper.selectById(report.getTargetId());
        return comment == null ? null : comment.getUserId();
    }
}