package com.gallery.gallerybackend.common.audit;

import com.gallery.gallerybackend.entity.AuditLog;
import com.gallery.gallerybackend.security.LoginUser;
import com.gallery.gallerybackend.service.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 审计切面：记录被 @Audit 标记接口的操作人、来源IP、参数摘要、耗时与成败
 */
@Slf4j
@Aspect
@Component
public class AuditLogAspect {

    private final AuditLogService auditLogService;

    public AuditLogAspect(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Around("@annotation(audit)")
    public Object record(ProceedingJoinPoint joinPoint, Audit audit) throws Throwable {
        AuditLog entry = new AuditLog();
        entry.setModule(audit.module());
        entry.setAction(audit.action());
        entry.setMethod(joinPoint.getSignature() == null ? null : joinPoint.getSignature().toShortString());
        entry.setParams(AuditParamFormatter.summarize(joinPoint.getArgs()));
        fillOperator(entry);
        fillIp(entry);

        long start = System.currentTimeMillis();
        try {
            Object result = joinPoint.proceed();
            entry.setSuccess(Boolean.TRUE);
            return result;
        } catch (Throwable throwable) {
            entry.setSuccess(Boolean.FALSE);
            entry.setErrorMsg(throwable.getMessage() == null
                    ? throwable.getClass().getSimpleName() : throwable.getMessage());
            throw throwable;
        } finally {
            entry.setCostMs((int) (System.currentTimeMillis() - start));
            // 审计写入异常已在服务层吞掉，不会覆盖原始业务异常
            auditLogService.record(entry);
        }
    }

    /**
     * 当前登录人：匿名接口（登录、注册）记录为空
     */
    private void fillOperator(AuditLog entry) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof LoginUser loginUser) {
            entry.setUserId(loginUser.getUserId());
            entry.setAccount(loginUser.getAccount());
        }
    }

    /**
     * 来源IP：优先取反向代理转发的 X-Forwarded-For 首段
     */
    private void fillIp(AuditLog entry) {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes servletAttributes)) {
            return;
        }
        HttpServletRequest request = servletAttributes.getRequest();
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            entry.setIp(forwarded.split(",")[0].trim());
        } else {
            entry.setIp(request.getRemoteAddr());
        }
    }
}
