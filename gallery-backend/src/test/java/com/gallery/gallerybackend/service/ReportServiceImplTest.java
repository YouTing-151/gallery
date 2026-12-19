package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.ReportHandleRequest;
import com.gallery.gallerybackend.entity.Comment;
import com.gallery.gallerybackend.entity.Report;
import com.gallery.gallerybackend.entity.Work;
import com.gallery.gallerybackend.mapper.CommentMapper;
import com.gallery.gallerybackend.mapper.ReportMapper;
import com.gallery.gallerybackend.mapper.UserMapper;
import com.gallery.gallerybackend.mapper.WorkMapper;
import com.gallery.gallerybackend.security.SecurityUtils;
import com.gallery.gallerybackend.service.impl.ReportServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 举报处理单元测试：举报人收到处理结果，被删评论作者收到删除通知
 */
@ExtendWith(MockitoExtension.class)
class ReportServiceImplTest {

    @Mock
    private ReportMapper reportMapper;

    @Mock
    private CommentMapper commentMapper;

    @Mock
    private UserMapper userMapper;

    @Mock
    private WorkMapper workMapper;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ReportServiceImpl reportService;

    @Test
    @DisplayName("处理举报删除评论：同时通知举报人和被删评论作者")
    void handleDeleteCommentNotifiesReporterAndAuthor() {
        Report report = new Report();
        report.setId(5L);
        report.setReporterId(1L);
        report.setTargetType("comment");
        report.setTargetId(9L);
        report.setStatus("pending");

        Comment comment = new Comment();
        comment.setId(9L);
        comment.setWorkId(2L);
        comment.setUserId(2L);
        comment.setContent("不当评论内容");

        Work work = new Work();
        work.setId(2L);
        work.setTitle("雨夜");

        when(reportMapper.selectById(5L)).thenReturn(report);
        when(commentMapper.selectById(9L)).thenReturn(comment);
        when(workMapper.selectById(2L)).thenReturn(work);

        ReportHandleRequest request = new ReportHandleRequest();
        request.setAction("delete_comment");
        request.setNote("已核实违规");

        try (MockedStatic<SecurityUtils> mocked = mockStatic(SecurityUtils.class)) {
            mocked.when(SecurityUtils::currentUserId).thenReturn(3L);
            reportService.handle(5L, request);
        }

        verify(commentMapper).deleteById(9L);
        verify(notificationService).notify(eq(1L), eq("report"), contains("违规评论已删除"),
                eq("已核实违规"), eq("/feedback?tab=reports"));
        verify(notificationService).notify(eq(2L), eq("system"), eq("你的评论已被删除"),
                contains("《雨夜》"), eq("/works/2"));
        verify(notificationService).notify(eq(2L), eq("system"), eq("你的评论已被删除"),
                contains("已核实违规"), eq("/works/2"));
    }
}