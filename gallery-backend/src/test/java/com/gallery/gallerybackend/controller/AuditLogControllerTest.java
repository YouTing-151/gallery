package com.gallery.gallerybackend.controller;

import com.gallery.gallerybackend.common.GlobalExceptionHandler;
import com.gallery.gallerybackend.dto.AuditLogQuery;
import com.gallery.gallerybackend.dto.AuditLogVO;
import com.gallery.gallerybackend.dto.PageResult;
import com.gallery.gallerybackend.service.AuditLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 审计日志查询接口测试：分页结构与查询条件透传
 */
@ExtendWith(MockitoExtension.class)
class AuditLogControllerTest {

    @Mock
    private AuditLogService auditLogService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuditLogController(auditLogService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("查询审计日志：返回分页结构与日志字段")
    void pageReturnsLogs() throws Exception {
        AuditLogVO vo = new AuditLogVO();
        vo.setId(1L);
        vo.setAccount("admin01");
        vo.setModule("用户管理");
        vo.setAction("禁用用户");
        vo.setSuccess(Boolean.TRUE);
        vo.setIp("10.0.0.8");
        vo.setCostMs(12);
        vo.setCreateTime(LocalDateTime.of(2026, 12, 7, 10, 0));
        when(auditLogService.page(any()))
                .thenReturn(PageResult.of(List.of(vo), 1, 1, 10));

        mockMvc.perform(get("/api/admin/audit-logs").param("module", "用户").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].action").value("禁用用户"))
                .andExpect(jsonPath("$.data.list[0].ip").value("10.0.0.8"));
    }

    @Test
    @DisplayName("查询条件透传：module 与 account 关键词进入查询对象")
    void queryParamsPassedThrough() throws Exception {
        when(auditLogService.page(any())).thenReturn(PageResult.of(List.of(), 0, 1, 10));

        mockMvc.perform(get("/api/admin/audit-logs")
                        .param("module", "商品").param("account", "admin").param("size", "20"))
                .andExpect(status().isOk());

        ArgumentCaptor<AuditLogQuery> captor = ArgumentCaptor.forClass(AuditLogQuery.class);
        verify(auditLogService).page(captor.capture());
        assertEquals("商品", captor.getValue().getModule());
        assertEquals("admin", captor.getValue().getAccount());
        assertEquals(20, captor.getValue().getSize());
    }
}
