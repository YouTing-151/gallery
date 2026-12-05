package com.gallery.gallerybackend.service.impl;

import com.gallery.gallerybackend.dto.AuditLogQuery;
import com.gallery.gallerybackend.dto.AuditLogVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.entity.AuditLog;
import com.gallery.gallerybackend.mapper.AuditLogMapper;
import com.gallery.gallerybackend.service.AuditLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 审计日志实现：写入做长度截断，查询做实体到 VO 转换
 */
@Slf4j
@Service
public class AuditLogServiceImpl implements AuditLogService {

    /** 与数据库列长度保持一致，避免超长插入报错 */
    private static final int METHOD_MAX = 200;

    private static final int PARAMS_MAX = 500;

    private static final int ERROR_MAX = 200;

    private final AuditLogMapper auditLogMapper;

    public AuditLogServiceImpl(AuditLogMapper auditLogMapper) {
        this.auditLogMapper = auditLogMapper;
    }

    @Override
    public void record(AuditLog entry) {
        if (entry == null) {
            return;
        }
        entry.setMethod(clip(entry.getMethod(), METHOD_MAX));
        entry.setParams(clip(entry.getParams(), PARAMS_MAX));
        entry.setErrorMsg(clip(entry.getErrorMsg(), ERROR_MAX));
        if (entry.getSuccess() == null) {
            entry.setSuccess(Boolean.TRUE);
        }
        if (entry.getCreateTime() == null) {
            entry.setCreateTime(LocalDateTime.now());
        }
        try {
            auditLogMapper.insert(entry);
        } catch (Exception e) {
            // 审计失败不能让正常业务回滚，只记录错误日志
            log.error("审计日志写入失败：module={}, action={}", entry.getModule(), entry.getAction(), e);
        }
    }

    @Override
    public PageResult<AuditLogVO> page(AuditLogQuery query) {
        List<AuditLog> logs = auditLogMapper.selectPage(query.getModule(), query.getAccount(),
                query.getOffset(), query.getSize());
        int total = auditLogMapper.countPage(query.getModule(), query.getAccount());
        List<AuditLogVO> list = new ArrayList<>();
        for (AuditLog item : logs) {
            list.add(toVO(item));
        }
        return PageResult.of(list, total, query.getPage(), query.getSize());
    }

    private AuditLogVO toVO(AuditLog item) {
        AuditLogVO vo = new AuditLogVO();
        vo.setId(item.getId());
        vo.setUserId(item.getUserId());
        vo.setAccount(item.getAccount());
        vo.setModule(item.getModule());
        vo.setAction(item.getAction());
        vo.setParams(item.getParams());
        vo.setIp(item.getIp());
        vo.setSuccess(item.getSuccess());
        vo.setErrorMsg(item.getErrorMsg());
        vo.setCostMs(item.getCostMs());
        vo.setCreateTime(item.getCreateTime());
        return vo;
    }

    private String clip(String value, int max) {
        if (value == null || value.length() <= max) {
            return value;
        }
        return value.substring(0, max - 1) + "…";
    }
}
