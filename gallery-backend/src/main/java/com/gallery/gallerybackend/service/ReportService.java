package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.dto.ReportHandleRequest;
import com.gallery.gallerybackend.dto.ReportQuery;
import com.gallery.gallerybackend.dto.ReportRequest;
import com.gallery.gallerybackend.dto.ReportVO;

/**
 * 举报业务：用户提交举报，博主/管理员在后台处理
 */
public interface ReportService {

    /** 提交举报，返回举报ID */
    Long create(ReportRequest request);

    /** 后台分页查询举报列表 */
    PageResult<ReportVO> page(ReportQuery query);

    /** 当前登录用户提交的举报及处理结果（反馈中心用） */
    PageResult<ReportVO> myReports(ReportQuery query);

    /**
     * 处理举报：
     * delete_comment 删除被举报评论；ban_user 封禁被举报用户；ignore 驳回举报
     */
    void handle(Long reportId, ReportHandleRequest request);
}