package com.smartpatrol.audit.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.audit.domain.LoginLog;
import com.smartpatrol.audit.domain.OperationLog;
import com.smartpatrol.audit.infrastructure.LoginLogMapper;
import com.smartpatrol.audit.infrastructure.OperationLogMapper;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class AuditLogService {
    private static final int DEFAULT_PAGE_SIZE = 20;

    private final OperationLogMapper operationLogMapper;
    private final LoginLogMapper loginLogMapper;
    private final AuditLogProperties properties;

    public AuditLogService(
        OperationLogMapper operationLogMapper,
        LoginLogMapper loginLogMapper,
        AuditLogProperties properties
    ) {
        this.operationLogMapper = operationLogMapper;
        this.loginLogMapper = loginLogMapper;
        this.properties = properties;
    }

    public void recordOperation(
        String operatorId,
        String action,
        String targetId,
        String result,
        String message,
        String remoteIp,
        String userAgent
    ) {
        OperationLog log = new OperationLog();
        log.setOperatorId(operatorId);
        log.setAction(action);
        log.setTargetId(targetId);
        log.setResult(result);
        log.setMessage(message);
        log.setRemoteIp(remoteIp);
        log.setUserAgent(userAgent);
        operationLogMapper.insert(log);
    }

    public void recordLogin(String userId, String result, String reason, String ip, String device) {
        LoginLog log = new LoginLog();
        log.setUserId(userId);
        log.setResult(result);
        log.setReason(reason);
        log.setIp(ip);
        log.setDevice(device);
        loginLogMapper.insert(log);

        if (shouldTriggerLoginAlert(result, userId, ip)) {
            recordOperation(userId, "login.alert", null, "ALERT", "login failures exceeded threshold", ip, device);
        }
    }

    public boolean isLoginBlocked(String userId, String ip) {
        int threshold = properties.getLoginFailureThreshold();
        if (threshold <= 0) {
            return false;
        }
        Instant cutoff = Instant.now().minus(Duration.ofMinutes(properties.getLoginFailureWindowMinutes()));
        LambdaQueryWrapper<LoginLog> wrapper = new LambdaQueryWrapper<LoginLog>()
            .eq(LoginLog::getResult, "FAILED")
            .ge(LoginLog::getCreatedAt, cutoff);
        if (userId != null && !userId.isBlank()) {
            wrapper.eq(LoginLog::getUserId, userId);
        } else if (ip != null && !ip.isBlank()) {
            wrapper.eq(LoginLog::getIp, ip);
        }
        long count = loginLogMapper.selectCount(wrapper);
        return count >= threshold;
    }

    public Page<OperationLog> pageOperations(
        long page,
        long size,
        String operatorId,
        String keyword,
        String result,
        Instant startAt,
        Instant endAt
    ) {
        Page<OperationLog> resultPage = new Page<>(page <= 0 ? 1 : page, size <= 0 ? DEFAULT_PAGE_SIZE : size);
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        if (operatorId != null && !operatorId.isBlank()) {
            wrapper.eq(OperationLog::getOperatorId, operatorId);
        }
        if (result != null && !result.isBlank()) {
            wrapper.eq(OperationLog::getResult, result.trim().toUpperCase(Locale.ROOT));
        }
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            wrapper.and(query -> query
                .like(OperationLog::getAction, trimmed)
                .or()
                .like(OperationLog::getTargetId, trimmed)
                .or()
                .like(OperationLog::getMessage, trimmed)
            );
        }
        if (startAt != null) {
            wrapper.ge(OperationLog::getCreatedAt, startAt);
        }
        if (endAt != null) {
            wrapper.le(OperationLog::getCreatedAt, endAt);
        }
        wrapper.orderByDesc(OperationLog::getCreatedAt);
        operationLogMapper.selectPage(resultPage, wrapper);
        return resultPage;
    }

    public Page<LoginLog> pageLoginLogs(
        long page,
        long size,
        String userId,
        String ip,
        String result,
        Instant startAt,
        Instant endAt
    ) {
        Page<LoginLog> resultPage = new Page<>(page <= 0 ? 1 : page, size <= 0 ? DEFAULT_PAGE_SIZE : size);
        LambdaQueryWrapper<LoginLog> wrapper = new LambdaQueryWrapper<>();
        if (userId != null && !userId.isBlank()) {
            wrapper.eq(LoginLog::getUserId, userId);
        }
        if (ip != null && !ip.isBlank()) {
            wrapper.eq(LoginLog::getIp, ip);
        }
        if (result != null && !result.isBlank()) {
            wrapper.eq(LoginLog::getResult, result.trim().toUpperCase(Locale.ROOT));
        }
        if (startAt != null) {
            wrapper.ge(LoginLog::getCreatedAt, startAt);
        }
        if (endAt != null) {
            wrapper.le(LoginLog::getCreatedAt, endAt);
        }
        wrapper.orderByDesc(LoginLog::getCreatedAt);
        loginLogMapper.selectPage(resultPage, wrapper);
        return resultPage;
    }

    public String maskIpIfNeeded(String ip) {
        if (ip == null || ip.isBlank() || !properties.isMaskIp()) {
            return ip;
        }
        if (ip.contains(".")) {
            String[] parts = ip.split("\\.");
            if (parts.length == 4) {
                return parts[0] + "." + parts[1] + ".*.*";
            }
        }
        if (ip.contains(":")) {
            String[] parts = ip.split(":");
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < Math.min(4, parts.length); i++) {
                if (i > 0) {
                    builder.append(':');
                }
                builder.append(parts[i]);
            }
            return builder.append("::").toString();
        }
        return ip;
    }

    @Scheduled(cron = "0 10 3 * * ?")
    public void purgeExpiredLogs() {
        int retentionDays = properties.getRetentionDays();
        if (retentionDays <= 0) {
            return;
        }
        Instant cutoff = Instant.now().minus(Duration.ofDays(retentionDays));
        operationLogMapper.delete(new LambdaQueryWrapper<OperationLog>().lt(OperationLog::getCreatedAt, cutoff));
        loginLogMapper.delete(new LambdaQueryWrapper<LoginLog>().lt(LoginLog::getCreatedAt, cutoff));
    }

    private boolean shouldTriggerLoginAlert(String result, String userId, String ip) {
        if (!properties.isAlertOnLoginFailure()) {
            return false;
        }
        if (result == null || !"FAILED".equalsIgnoreCase(result)) {
            return false;
        }
        int threshold = properties.getLoginFailureThreshold();
        if (threshold <= 0) {
            return false;
        }
        Instant cutoff = Instant.now().minus(Duration.ofMinutes(properties.getLoginFailureWindowMinutes()));
        LambdaQueryWrapper<LoginLog> wrapper = new LambdaQueryWrapper<LoginLog>()
            .eq(LoginLog::getResult, "FAILED")
            .ge(LoginLog::getCreatedAt, cutoff);
        if (userId != null && !userId.isBlank()) {
            wrapper.eq(LoginLog::getUserId, userId);
        } else if (ip != null && !ip.isBlank()) {
            wrapper.eq(LoginLog::getIp, ip);
        }
        long count = loginLogMapper.selectCount(wrapper);
        return count >= threshold;
    }
}
