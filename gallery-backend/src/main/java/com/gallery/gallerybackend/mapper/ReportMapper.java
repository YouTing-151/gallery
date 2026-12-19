package com.gallery.gallerybackend.mapper;

import com.gallery.gallerybackend.dto.ReportQuery;
import com.gallery.gallerybackend.dto.ReportVO;
import com.gallery.gallerybackend.entity.Report;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 举报表 Mapper
 */
@Mapper
public interface ReportMapper {

    int insert(Report report);

    Report selectById(@Param("id") Long id);

    /** 同一举报人对同一对象的待处理举报数（防重复提交） */
    int countPending(@Param("reporterId") Long reporterId,
                     @Param("targetType") String targetType,
                     @Param("targetId") Long targetId);

    /** 后台分页查询举报，联表带出举报人/处理人昵称与被举报对象摘要 */
    List<ReportVO> selectPage(@Param("query") ReportQuery query,
                              @Param("offset") int offset,
                              @Param("size") int size);

    int countPage(@Param("query") ReportQuery query);

    /** 当前用户提交的举报（带处理结果），按时间倒序 */
    List<ReportVO> selectMine(@Param("reporterId") Long reporterId,
                              @Param("status") String status,
                              @Param("offset") int offset,
                              @Param("size") int size);

    int countMine(@Param("reporterId") Long reporterId, @Param("status") String status);

    int updateHandle(@Param("id") Long id,
                     @Param("status") String status,
                     @Param("handlerId") Long handlerId,
                     @Param("handleNote") String handleNote,
                     @Param("handleTime") LocalDateTime handleTime);
}