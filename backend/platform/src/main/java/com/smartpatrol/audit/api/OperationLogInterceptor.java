package com.smartpatrol.audit.api;

import cn.dev33.satoken.stp.StpUtil;
import com.smartpatrol.audit.application.AuditLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class OperationLogInterceptor implements HandlerInterceptor {
    private final AuditLogService auditLogService;

    public OperationLogInterceptor(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @Override
    public void afterCompletion(
        HttpServletRequest request,
        HttpServletResponse response,
        Object handler,
        Exception ex
    ) {
        String method = request.getMethod();
        if ("GET".equalsIgnoreCase(method)) {
            return;
        }
        String path = request.getRequestURI();
        if (path.startsWith("/api/logs") || path.startsWith("/api/auth/login")) {
            return;
        }
        String action = buildAction(method, path, handler);
        String operator = resolveOperator();
        String targetId = resolveTargetId(path);
        String result = resolveResult(response, ex);
        String message = ex == null ? null : ex.getMessage();
        try {
            auditLogService.recordOperation(
                operator,
                action,
                targetId,
                result,
                message,
                request.getRemoteAddr(),
                request.getHeader("User-Agent")
            );
        } catch (Exception ignored) {
            // ignore logging failures
        }
    }

    private String buildAction(String method, String path, Object handler) {
        if (handler instanceof HandlerMethod handlerMethod) {
            String owner = handlerMethod.getBeanType().getSimpleName();
            String name = handlerMethod.getMethod().getName();
            return method.toUpperCase() + " " + path + " [" + owner + "." + name + "]";
        }
        return method.toUpperCase() + " " + path;
    }

    private String resolveOperator() {
        if (StpUtil.isLogin()) {
            return StpUtil.getLoginIdAsString();
        }
        return "anonymous";
    }

    private String resolveTargetId(String path) {
        if (path == null || path.isBlank()) {
            return null;
        }
        String normalized = path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
        int index = normalized.lastIndexOf('/');
        if (index < 0 || index == normalized.length() - 1) {
            return null;
        }
        String last = normalized.substring(index + 1);
        if (last.isBlank() || "api".equalsIgnoreCase(last)) {
            return null;
        }
        return last.length() > 64 ? last.substring(0, 64) : last;
    }

    private String resolveResult(HttpServletResponse response, Exception ex) {
        if (ex != null) {
            return "FAILED";
        }
        int status = response == null ? 200 : response.getStatus();
        return status >= 400 ? "FAILED" : "SUCCESS";
    }
}
