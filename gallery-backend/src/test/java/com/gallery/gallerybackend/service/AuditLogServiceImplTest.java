package com.gallery.gallerybackend.service;

import com.gallery.gallerybackend.dto.AuditLogQuery;
import com.gallery.gallerybackend.dto.AuditLogVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.entity.AuditLog;
import com.gallery.gallerybackend.mapper.AuditLogMapper;
import com.gallery.gallerybackend.service.impl.AuditLogServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 审计日志服务单元测试：超长截断、默认值、查询转换、写入失败不影响业务
 */
@ExtendWith(MockitoExtension.class)
class AuditLogServiceImplTest {

    @Mock
    private AuditLogMapper auditLogMapper;

    private AuditLogServiceImpl auditLogService;

    @BeforeEach
    void setUp() {
        auditLogService = new AuditLogServiceImpl(auditLogMapper);
    }

    @Test
    @DisplayName("写入时补齐默认值：成功标记与操作时间")
    void recordFillsDefaults() {
        AuditLog entry = new AuditLog();
        entry.setModule("用户管理");
        entry.setAction("新增用户");

        auditLogService.record(entry);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogMapper).insert(captor.capture());
        AuditLog saved = captor.getValue();
        assertTrue(saved.getSuccess());
        assertNotNull(saved.getCreateTime());
    }

    @Test
    @DisplayName("超长参数按列长度截断，超出部分用省略号")
    void recordTruncatesLongText() {
        AuditLog entry = new AuditLog();
        entry.setModule("商品管理");
        entry.setAction("批量改价");
        entry.setParams("x".repeat(800));

        auditLogService.record(entry);

        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogMapper).insert(captor.capture());
        assertEquals(500, captor.getValue().getParams().length());
        assertTrue(captor.getValue().getParams().endsWith("…"));
    }

    @Test
    @DisplayName("写入失败不抛异常，避免影响业务主流程")
    void recordFailureIsSwallowed() {
        AuditLog entry = new AuditLog();
        entry.setModule("订单管理");
        entry.setAction("发货");
        doThrow(new RuntimeException("db down")).when(auditLogMapper).insert(any());

        auditLogService.record(entry);
        // 没有异常抛出即通过
    }

    @Test
    @DisplayName("分页查询：实体转 VO 并返回总数")
    void pageReturnsVo() {
        AuditLogQuery query = new AuditLogQuery();
        query.setPage(2);
        query.setSize(5);
        AuditLog log = new AuditLog();
        log.setId(7L);
        log.setAccount("admin01");
        log.setModule("用户管理");
        log.setAction("禁用用户");
        log.setSuccess(Boolean.FALSE);
        when(auditLogMapper.selectPage(null, null, 5, 5)).thenReturn(List.of(log));
        when(auditLogMapper.countPage(null, null)).thenReturn(12);

        PageResult<AuditLogVO> result = auditLogService.page(query);

        assertEquals(12, result.getTotal());
        assertEquals(2, result.getPage());
        assertEquals(5, result.getSize());
        assertEquals(1, result.getList().size());
        assertEquals("禁用用户", result.getList().get(0).getAction());
        assertEquals(Boolean.FALSE, result.getList().get(0).getSuccess());
    }

    @Test
    @DisplayName("分页参数越界时被收敛：size 上限 100、页码最小 1")
    void pageParamsClamped() {
        AuditLogQuery query = new AuditLogQuery();
        query.setPage(0);
        query.setSize(500);
        when(auditLogMapper.selectPage(null, null, 0, 100)).thenReturn(List.of());
        when(auditLogMapper.countPage(any(), any())).thenReturn(0);

        PageResult<AuditLogVO> result = auditLogService.page(query);

        assertEquals(100, result.getSize());
        verify(auditLogMapper).selectPage(null, null, 0, 100);
        verify(auditLogMapper, org.mockito.Mockito.times(1)).countPage(any(), any());
        verify(auditLogMapper, org.mockito.Mockito.never()).insert(any());
        assertTrue(result.getList().isEmpty());
    }

    @Test
    @DisplayName("空对象直接忽略，不落库")
    void nullEntryIgnored() {
        auditLogService.record(null);
        verify(auditLogMapper, org.mockito.Mockito.never()).insert(any());
    }
}
