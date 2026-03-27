package com.smartpatrol.algorithm.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartpatrol.algorithm.api.AlgorithmDtos;
import com.smartpatrol.algorithm.domain.AlgorithmInstance;
import com.smartpatrol.algorithm.domain.AlgorithmInstanceHealth;
import com.smartpatrol.algorithm.domain.AlgorithmInstanceHealthLog;
import com.smartpatrol.algorithm.infrastructure.AlgorithmInstanceHealthLogMapper;
import com.smartpatrol.algorithm.infrastructure.AlgorithmInstanceHealthMapper;
import com.smartpatrol.algorithm.infrastructure.AlgorithmInstanceMapper;
import com.smartpatrol.algorithm.domain.AlgorithmAlertTemplate;
import com.smartpatrol.fleet.domain.DeviceIssue;
import com.smartpatrol.fleet.infrastructure.DeviceIssueMapper;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlgorithmMonitorService {
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final Duration HEARTBEAT_TIMEOUT = Duration.ofMinutes(5);
    private static final List<AlgorithmDtos.AlertTemplateResponse> DEFAULT_ALERT_TEMPLATES = List.of(
        new AlgorithmDtos.AlertTemplateResponse("heartbeat_timeout", "心跳超时", "HIGH", "实例心跳超时"),
        new AlgorithmDtos.AlertTemplateResponse("runtime_error", "运行异常", "HIGH", "实例运行异常"),
        new AlgorithmDtos.AlertTemplateResponse("heartbeat_missing", "心跳缺失", "MEDIUM", "实例未上报心跳")
    );

    private final AlgorithmInstanceMapper instanceMapper;
    private final AlgorithmInstanceHealthMapper healthMapper;
    private final AlgorithmInstanceHealthLogMapper healthLogMapper;
    private final DeviceIssueMapper issueMapper;
    private final AlgorithmAlertProperties alertProperties;
    private final AlgorithmAlertTemplateService templateService;

    public AlgorithmMonitorService(
        AlgorithmInstanceMapper instanceMapper,
        AlgorithmInstanceHealthMapper healthMapper,
        AlgorithmInstanceHealthLogMapper healthLogMapper,
        DeviceIssueMapper issueMapper,
        AlgorithmAlertProperties alertProperties,
        AlgorithmAlertTemplateService templateService
    ) {
        this.instanceMapper = instanceMapper;
        this.healthMapper = healthMapper;
        this.healthLogMapper = healthLogMapper;
        this.issueMapper = issueMapper;
        this.alertProperties = alertProperties;
        this.templateService = templateService;
    }

    public AlgorithmDtos.HealthResponse getHealth(Long instanceId) {
        AlgorithmInstance instance = getInstance(instanceId);
        AlgorithmInstanceHealth health = findHealth(instance.getId());
        return toResponse(health);
    }

    public Page<AlgorithmInstanceHealth> pageHealth(long page, long size, String status) {
        long resolvedSize = size <= 0 ? DEFAULT_PAGE_SIZE : size;
        Page<AlgorithmInstanceHealth> result = new Page<>(page <= 0 ? 1 : page, resolvedSize);
        LambdaQueryWrapper<AlgorithmInstanceHealth> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(AlgorithmInstanceHealth::getStatus, status.trim().toUpperCase(Locale.ROOT));
        }
        wrapper.orderByDesc(AlgorithmInstanceHealth::getUpdatedAt);
        healthMapper.selectPage(result, wrapper);
        return result;
    }

    public List<AlgorithmInstanceHealth> listHealth(String status) {
        LambdaQueryWrapper<AlgorithmInstanceHealth> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            wrapper.eq(AlgorithmInstanceHealth::getStatus, status.trim().toUpperCase(Locale.ROOT));
        }
        wrapper.orderByDesc(AlgorithmInstanceHealth::getUpdatedAt);
        return healthMapper.selectList(wrapper);
    }

    public Page<AlgorithmInstanceHealthLog> pageHealthLogs(Long instanceId, long page, long size) {
        long resolvedSize = size <= 0 ? DEFAULT_PAGE_SIZE : size;
        Page<AlgorithmInstanceHealthLog> result = new Page<>(page <= 0 ? 1 : page, resolvedSize);
        if (instanceId == null) {
            return result;
        }
        LambdaQueryWrapper<AlgorithmInstanceHealthLog> wrapper = new LambdaQueryWrapper<AlgorithmInstanceHealthLog>()
            .eq(AlgorithmInstanceHealthLog::getInstanceId, instanceId)
            .orderByDesc(AlgorithmInstanceHealthLog::getHeartbeatAt)
            .orderByDesc(AlgorithmInstanceHealthLog::getCreatedAt);
        healthLogMapper.selectPage(result, wrapper);
        return result;
    }

    @Transactional
    public AlgorithmDtos.HealthResponse reportHeartbeat(Long instanceId, AlgorithmDtos.HeartbeatRequest request) {
        AlgorithmInstance instance = getInstance(instanceId);
        AlgorithmInstanceHealth health = findHealth(instance.getId());
        if (health == null) {
            health = new AlgorithmInstanceHealth();
            health.setInstanceId(instance.getId());
        }
        if (request != null && request.status() != null && !request.status().isBlank()) {
            health.setStatus(request.status().trim().toUpperCase(Locale.ROOT));
        } else if (health.getStatus() == null) {
            health.setStatus(instance.getStatus() == null ? null : instance.getStatus().name());
        }
        if (request != null && request.message() != null) {
            health.setMessage(request.message());
        }
        health.setLastHeartbeat(Instant.now());
        if (health.getId() == null) {
            healthMapper.insert(health);
        } else {
            healthMapper.updateById(health);
        }
        recordHealthLog(health);
        return toResponse(health);
    }

    public AlgorithmDtos.HealthResponse toResponse(AlgorithmInstanceHealth health) {
        AlertDecision decision = evaluateAlert(health);
        return AlgorithmDtos.HealthResponse.from(health, decision.level, decision.reason);
    }

    public List<AlgorithmDtos.AlertTemplateResponse> listAlertTemplates() {
        List<AlgorithmAlertTemplate> templates = templateService.listActive();
        if (templates != null && !templates.isEmpty()) {
            return templates.stream()
                .map(template -> new AlgorithmDtos.AlertTemplateResponse(
                    template.getCode(),
                    template.getName(),
                    template.getLevel(),
                    template.getReason()
                ))
                .collect(Collectors.toList());
        }
        List<AlgorithmAlertProperties.AlertTemplate> configured = alertProperties.getTemplates();
        if (configured == null || configured.isEmpty()) {
            return DEFAULT_ALERT_TEMPLATES;
        }
        return configured.stream()
            .map(template -> new AlgorithmDtos.AlertTemplateResponse(
                template.getCode(),
                template.getName(),
                template.getLevel(),
                template.getReason()
            ))
            .collect(Collectors.toList());
    }

    @Transactional
    public DeviceIssue pushAlert(Long instanceId, String reasonOverride, String levelOverride) {
        AlgorithmInstance instance = getInstance(instanceId);
        AlgorithmInstanceHealth health = findHealth(instance.getId());
        AlertDecision decision = evaluateAlert(health);
        if (!"ALERT".equalsIgnoreCase(decision.level)) {
            throw new ApiException(ErrorCode.INVALID_STATE, "instance health ok", null);
        }
        DeviceIssue existing = issueMapper.selectOne(
            new LambdaQueryWrapper<DeviceIssue>()
                .eq(DeviceIssue::getTargetType, "ALGORITHM_INSTANCE")
                .eq(DeviceIssue::getTargetId, instance.getId())
                .eq(DeviceIssue::getStatus, "OPEN")
                .orderByDesc(DeviceIssue::getReportedAt)
                .last("limit 1")
        );
        if (existing != null) {
            return existing;
        }
        DeviceIssue issue = new DeviceIssue();
        issue.setTargetType("ALGORITHM_INSTANCE");
        issue.setTargetId(instance.getId());
        issue.setTitle("算法实例告警");
        issue.setLevel(resolveLevel(levelOverride, health));
        issue.setStatus("OPEN");
        issue.setDescription(resolveDescription(reasonOverride, decision, health));
        issue.setReportedAt(Instant.now());
        issueMapper.insert(issue);
        return issue;
    }

    private AlgorithmInstance getInstance(Long instanceId) {
        if (instanceId == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "instanceId required", null);
        }
        AlgorithmInstance instance = instanceMapper.selectById(instanceId);
        if (instance == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "algorithm instance not found", instanceId);
        }
        return instance;
    }

    private AlgorithmInstanceHealth findHealth(Long instanceId) {
        return healthMapper.selectOne(
            new LambdaQueryWrapper<AlgorithmInstanceHealth>()
                .eq(AlgorithmInstanceHealth::getInstanceId, instanceId)
                .last("limit 1")
        );
    }

    private AlertDecision evaluateAlert(AlgorithmInstanceHealth health) {
        if (health == null) {
            return new AlertDecision("ALERT", "no heartbeat");
        }
        String status = health.getStatus();
        if (status != null && "ERROR".equalsIgnoreCase(status)) {
            return new AlertDecision("ALERT", "runtime error");
        }
        Instant heartbeat = health.getLastHeartbeat();
        if (heartbeat == null) {
            return new AlertDecision("ALERT", "heartbeat missing");
        }
        if (heartbeat.isBefore(Instant.now().minus(HEARTBEAT_TIMEOUT))) {
            return new AlertDecision("ALERT", "heartbeat timeout");
        }
        return new AlertDecision("OK", null);
    }

    private void recordHealthLog(AlgorithmInstanceHealth health) {
        if (health == null || health.getInstanceId() == null) {
            return;
        }
        AlgorithmInstanceHealthLog log = new AlgorithmInstanceHealthLog();
        log.setInstanceId(health.getInstanceId());
        log.setStatus(health.getStatus());
        log.setMessage(health.getMessage());
        log.setHeartbeatAt(health.getLastHeartbeat());
        healthLogMapper.insert(log);
    }

    private String resolveLevel(String override, AlgorithmInstanceHealth health) {
        if (override != null && !override.isBlank()) {
            return override.trim().toUpperCase(Locale.ROOT);
        }
        if (health != null && health.getStatus() != null && "ERROR".equalsIgnoreCase(health.getStatus())) {
            return "HIGH";
        }
        return "MEDIUM";
    }

    private String resolveDescription(String override, AlertDecision decision, AlgorithmInstanceHealth health) {
        if (override != null && !override.isBlank()) {
            return override.trim();
        }
        String reason = decision == null ? null : decision.reason;
        String message = health == null ? null : health.getMessage();
        if (message != null && !message.isBlank()) {
            return reason == null ? message : reason + " - " + message;
        }
        return reason;
    }

    private record AlertDecision(String level, String reason) {}
}
