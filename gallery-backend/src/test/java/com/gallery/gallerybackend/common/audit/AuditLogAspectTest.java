package com.gallery.gallerybackend.common.audit;

import com.gallery.gallerybackend.common.BusinessException;
import com.gallery.gallerybackend.common.ResultCode;
import com.gallery.gallerybackend.dto.LoginRequest;
import com.gallery.gallerybackend.entity.AuditLog;
import com.gallery.gallerybackend.security.LoginUser;
import com.gallery.gallerybackend.service.AuditLogService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 审计切面：成功/失败都落日志，异常继续抛给上层
 */
@ExtendWith(MockitoExtension.class)
class AuditLogAspectTest {

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private ProceedingJoinPoint joinPoint;

    @Mock
    private Signature signature;

    private AuditLogAspect aspect;

    private Audit audit;

    /** 用来取出真实的 @Audit 注解 */
    private static class Target {

        @Audit(module = "用户管理", action = "禁用用户")
        public void updateStatus() {
        }
    }

    @BeforeEach
    void setUp() throws NoSuchMethodException {
        aspect = new AuditLogAspect(auditLogService);
        audit = Target.class.getDeclaredMethod("updateStatus").getAnnotation(Audit.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.toShortString()).thenReturn("UserAdminController.updateStatus()");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    @DisplayName("接口成功：记录模块、动作、耗时与成功标记")
    void recordSuccess() throws Throwable {
        when(joinPoint.getArgs()).thenReturn(new Object[]{1L, 0});
        when(joinPoint.proceed()).thenReturn("ok");

        Object result = aspect.record(joinPoint, audit);

        assertEquals("ok", result);
        AuditLog entry = captureEntry();
        assertEquals("用户管理", entry.getModule());
        assertEquals("禁用用户", entry.getAction());
        assertTrue(entry.getSuccess());
        assertNotNull(entry.getCostMs());
        assertTrue(entry.getParams().contains("1"));
    }

    @Test
    @DisplayName("接口异常：同样落日志，标记失败并保留原因，异常继续抛出")
    void recordFailureAndRethrow() throws Throwable {
        when(joinPoint.getArgs()).thenReturn(new Object[]{"user01"});
        when(joinPoint.proceed()).thenThrow(new BusinessException(ResultCode.FORBIDDEN, "不能禁用自己"));

        BusinessException ex = assertThrows(BusinessException.class, () -> aspect.record(joinPoint, audit));

        assertEquals("不能禁用自己", ex.getMessage());
        AuditLog entry = captureEntry();
        assertFalse(entry.getSuccess());
        assertEquals("不能禁用自己", entry.getErrorMsg());
    }

    @Test
    @DisplayName("记录当前登录人与来源IP，登录参数中的密码打码")
    void recordOperatorAndIp() throws Throwable {
        LoginRequest request = new LoginRequest();
        request.setAccount("admin01");
        request.setPassword("123456");
        request.setRole("admin");
        when(joinPoint.getArgs()).thenReturn(new Object[]{request});
        when(joinPoint.proceed()).thenReturn("ok");

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        new LoginUser(2L, "admin01", "管理小助手", "admin", List.of("admin"), List.of("user:list")),
                        null, List.of()));
        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        servletRequest.setRemoteAddr("10.0.0.8");
        servletRequest.addHeader("X-Forwarded-For", "1.2.3.4, 10.0.0.8");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(servletRequest));

        aspect.record(joinPoint, audit);

        AuditLog entry = captureEntry();
        assertEquals(2L, entry.getUserId());
        assertEquals("admin01", entry.getAccount());
        assertEquals("1.2.3.4", entry.getIp());
        assertFalse(entry.getParams().contains("123456"));
    }

    private AuditLog captureEntry() {
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogService).record(captor.capture());
        return captor.getValue();
    }
}
