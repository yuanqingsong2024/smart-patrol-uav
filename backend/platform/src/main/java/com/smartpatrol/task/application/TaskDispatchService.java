package com.smartpatrol.task.application;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartpatrol.plan.api.PlanDtos;
import com.smartpatrol.plan.application.PlanDjiTaskModelService;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.task.api.TaskExtraDtos;
import com.smartpatrol.task.domain.Task;
import com.smartpatrol.task.domain.TaskDispatchAudit;
import com.smartpatrol.task.infrastructure.TaskDispatchAuditMapper;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class TaskDispatchService {
    private static final int MAX_RECORDS = 100;

    private final TaskDispatchAuditMapper dispatchAuditMapper;
    private final TaskService taskService;
    private final PlanDjiTaskModelService planDjiTaskModelService;
    private final ObjectMapper objectMapper;
    private final long dispatchTimeoutSeconds;
    private final int dispatchMaxRetries;
    private final Set<String> retryableStatuses;

    public TaskDispatchService(
        TaskDispatchAuditMapper dispatchAuditMapper,
        TaskService taskService,
        PlanDjiTaskModelService planDjiTaskModelService,
        ObjectMapper objectMapper,
        @Value("${task.dispatch.timeout-seconds:300}") long dispatchTimeoutSeconds,
        @Value("${task.dispatch.max-retries:2}") int dispatchMaxRetries,
        @Value("${task.dispatch.retryable-statuses:FAILED,TIMEOUT,REJECTED}") String retryableStatuses
    ) {
        this.dispatchAuditMapper = dispatchAuditMapper;
        this.taskService = taskService;
        this.planDjiTaskModelService = planDjiTaskModelService;
        this.objectMapper = objectMapper;
        this.dispatchTimeoutSeconds = Math.max(dispatchTimeoutSeconds, 30);
        this.dispatchMaxRetries = Math.max(dispatchMaxRetries, 0);
        this.retryableStatuses = parseStatuses(retryableStatuses);
    }

    public TaskExtraDtos.TaskDispatchResponse dispatch(Long taskId, TaskExtraDtos.TaskDispatchRequest request) {
        if (request == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Dispatch payload required", null);
        }
        Task task = taskService.get(taskId);
        String requestId = normalizeRequestId(request.requestId());
        TaskDispatchAudit existing = dispatchAuditMapper.selectOne(
            new LambdaQueryWrapper<TaskDispatchAudit>()
                .eq(TaskDispatchAudit::getTaskId, task.getId())
                .eq(TaskDispatchAudit::getRequestId, requestId)
                .orderByDesc(TaskDispatchAudit::getDispatchedAt)
                .last("limit 1")
        );
        if (existing != null) {
            return new TaskExtraDtos.TaskDispatchResponse(
                existing.getId() == null ? null : existing.getId().toString(),
                existing.getRequestId(),
                existing.getStatus(),
                readPayload(existing.getPayload()),
                existing.getDispatchedAt()
            );
        }
        Map<String, Object> payload = resolvePayload(task, request);
        String payloadJson = writePayload(payload);
        TaskDispatchAudit audit = new TaskDispatchAudit();
        audit.setTaskId(task.getId());
        audit.setPlanId(task.getPlanId());
        audit.setDeviceId(task.getDeviceId());
        audit.setRequestId(requestId);
        audit.setAction("DISPATCH");
        audit.setStatus("DISPATCHED");
        audit.setRetryCount(0);
        audit.setPayload(payloadJson);
        audit.setMessage(trimMessage(request.note()));
        audit.setDispatchedAt(Instant.now());
        dispatchAuditMapper.insert(audit);
        return new TaskExtraDtos.TaskDispatchResponse(
            audit.getId() == null ? null : audit.getId().toString(),
            requestId,
            audit.getStatus(),
            payload,
            audit.getDispatchedAt()
        );
    }

    public TaskExtraDtos.TaskDispatchAckResponse acknowledge(Long taskId, TaskExtraDtos.TaskDispatchAckRequest request) {
        if (request == null || request.requestId() == null || request.requestId().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "requestId required", null);
        }
        Task task = taskService.get(taskId);
        TaskDispatchAudit audit = dispatchAuditMapper.selectOne(
            new LambdaQueryWrapper<TaskDispatchAudit>()
                .eq(TaskDispatchAudit::getTaskId, task.getId())
                .eq(TaskDispatchAudit::getRequestId, request.requestId())
                .orderByDesc(TaskDispatchAudit::getDispatchedAt)
                .last("limit 1")
        );
        if (audit == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Dispatch record not found", request.requestId());
        }
        String status = normalizeStatus(request.status());
        audit.setStatus(status);
        audit.setMessage(trimMessage(request.message()));
        audit.setResponse(writePayload(request.response()));
        audit.setAcknowledgedAt(request.reportedAt() == null ? Instant.now() : request.reportedAt());
        dispatchAuditMapper.updateById(audit);
        TaskExtraDtos.TaskStatusReportResponse report = taskService.reportStatus(
            taskId,
            new TaskExtraDtos.TaskStatusReportRequest(
                "DJI",
                request.status(),
                request.stage(),
                request.message(),
                audit.getAcknowledgedAt()
            )
        );
        return new TaskExtraDtos.TaskDispatchAckResponse(
            audit.getId() == null ? null : audit.getId().toString(),
            audit.getRequestId(),
            audit.getStatus(),
            report.mappedStatus(),
            report.updated(),
            audit.getAcknowledgedAt()
        );
    }

    public TaskExtraDtos.TaskDispatchResponse retry(Long taskId, TaskExtraDtos.TaskDispatchRetryRequest request) {
        Task task = taskService.get(taskId);
        TaskDispatchAudit target = resolveRetryTarget(task, request);
        if (target == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Dispatch record not found", taskId);
        }
        String status = target.getStatus() == null ? "" : target.getStatus().trim().toUpperCase();
        if (!retryableStatuses.contains(status)) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Dispatch not retryable", status);
        }
        Integer retryCount = target.getRetryCount() == null ? 0 : target.getRetryCount();
        if (retryCount >= dispatchMaxRetries) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Retry limit exceeded", retryCount);
        }
        String newRequestId = request == null || request.newRequestId() == null || request.newRequestId().isBlank()
            ? UUID.randomUUID().toString()
            : request.newRequestId().trim();
        Map<String, Object> payload = readPayload(target.getPayload());
        TaskDispatchAudit audit = new TaskDispatchAudit();
        audit.setTaskId(task.getId());
        audit.setPlanId(task.getPlanId());
        audit.setDeviceId(task.getDeviceId());
        audit.setRequestId(newRequestId);
        audit.setAction("DISPATCH");
        audit.setStatus("DISPATCHED");
        audit.setRetryCount(retryCount + 1);
        audit.setPayload(target.getPayload());
        audit.setMessage(trimMessage(request == null ? null : request.note()));
        audit.setDispatchedAt(Instant.now());
        dispatchAuditMapper.insert(audit);
        return new TaskExtraDtos.TaskDispatchResponse(
            audit.getId() == null ? null : audit.getId().toString(),
            audit.getRequestId(),
            audit.getStatus(),
            payload,
            audit.getDispatchedAt()
        );
    }

    public TaskExtraDtos.TaskDispatchTimeoutResponse checkTimeouts(Long taskId) {
        Task task = taskService.get(taskId);
        Instant cutoff = Instant.now().minusSeconds(dispatchTimeoutSeconds);
        List<TaskDispatchAudit> pending = dispatchAuditMapper.selectList(
            new LambdaQueryWrapper<TaskDispatchAudit>()
                .eq(TaskDispatchAudit::getTaskId, taskId)
                .eq(TaskDispatchAudit::getStatus, "DISPATCHED")
                .le(TaskDispatchAudit::getDispatchedAt, cutoff)
        );
        if (pending.isEmpty()) {
            return new TaskExtraDtos.TaskDispatchTimeoutResponse(0, 0, Instant.now());
        }
        int cancelled = 0;
        for (TaskDispatchAudit audit : pending) {
            audit.setStatus("TIMEOUT");
            audit.setMessage("dispatch ack timeout");
            audit.setAcknowledgedAt(Instant.now());
            dispatchAuditMapper.updateById(audit);
            TaskExtraDtos.TaskStatusReportResponse report = taskService.reportStatus(
                taskId,
                new TaskExtraDtos.TaskStatusReportRequest(
                    "DJI",
                    "CANCELLED",
                    "DISPATCH_TIMEOUT",
                    "dispatch ack timeout",
                    audit.getAcknowledgedAt()
                )
            );
            if (report.updated()) {
                cancelled += 1;
            }
        }
        return new TaskExtraDtos.TaskDispatchTimeoutResponse(pending.size(), cancelled, Instant.now());
    }

    public List<TaskExtraDtos.TaskDispatchRecordResponse> list(Long taskId) {
        taskService.get(taskId);
        List<TaskDispatchAudit> records = dispatchAuditMapper.selectList(
            new LambdaQueryWrapper<TaskDispatchAudit>()
                .eq(TaskDispatchAudit::getTaskId, taskId)
                .orderByDesc(TaskDispatchAudit::getDispatchedAt)
                .orderByDesc(TaskDispatchAudit::getCreatedAt)
                .last("limit " + MAX_RECORDS)
        );
        return records.stream()
            .map(TaskExtraDtos.TaskDispatchRecordResponse::from)
            .toList();
    }

    private Map<String, Object> resolvePayload(Task task, TaskExtraDtos.TaskDispatchRequest request) {
        if (request.payload() != null && !request.payload().isEmpty()) {
            return request.payload();
        }
        Long planId = task.getPlanId();
        if (planId == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "PlanId required to build payload", task.getId());
        }
        PlanDtos.DjiTaskModelResponse model = planDjiTaskModelService.build(planId, request.version());
        return model.model();
    }

    private TaskDispatchAudit resolveRetryTarget(Task task, TaskExtraDtos.TaskDispatchRetryRequest request) {
        if (request != null) {
            if (request.dispatchId() != null && !request.dispatchId().isBlank()) {
                try {
                    Long id = Long.parseLong(request.dispatchId());
                    TaskDispatchAudit audit = dispatchAuditMapper.selectById(id);
                    if (audit != null && audit.getTaskId() != null && audit.getTaskId().equals(task.getId())) {
                        return audit;
                    }
                } catch (NumberFormatException ignored) {
                    // ignore invalid dispatch id
                }
            }
            if (request.requestId() != null && !request.requestId().isBlank()) {
                return dispatchAuditMapper.selectOne(
                    new LambdaQueryWrapper<TaskDispatchAudit>()
                        .eq(TaskDispatchAudit::getTaskId, task.getId())
                        .eq(TaskDispatchAudit::getRequestId, request.requestId())
                        .orderByDesc(TaskDispatchAudit::getDispatchedAt)
                        .last("limit 1")
                );
            }
        }
        return dispatchAuditMapper.selectOne(
            new LambdaQueryWrapper<TaskDispatchAudit>()
                .eq(TaskDispatchAudit::getTaskId, task.getId())
                .in(TaskDispatchAudit::getStatus, retryableStatuses)
                .orderByDesc(TaskDispatchAudit::getDispatchedAt)
                .last("limit 1")
        );
    }

    private String normalizeRequestId(String requestId) {
        if (requestId == null || requestId.isBlank()) {
            return UUID.randomUUID().toString();
        }
        return requestId.trim();
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return "UNKNOWN";
        }
        return status.trim().toUpperCase();
    }

    private String writePayload(Map<String, Object> payload) {
        if (payload == null || payload.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid payload", ex.getMessage());
        }
    }

    private Map<String, Object> readPayload(String payload) {
        if (payload == null || payload.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(payload, new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid payload", ex.getMessage());
        }
    }

    private Set<String> parseStatuses(String statuses) {
        if (statuses == null || statuses.isBlank()) {
            return Set.of("FAILED", "TIMEOUT", "REJECTED");
        }
        return java.util.Arrays.stream(statuses.split(","))
            .map(String::trim)
            .filter(value -> !value.isBlank())
            .map(String::toUpperCase)
            .collect(Collectors.toSet());
    }

    private String trimMessage(String message) {
        if (message == null) {
            return null;
        }
        String trimmed = message.trim();
        if (trimmed.length() <= 240) {
            return trimmed;
        }
        return trimmed.substring(0, 240);
    }
}
