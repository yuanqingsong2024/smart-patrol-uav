package com.smartpatrol.task.application;

import com.smartpatrol.plan.domain.Plan;
import com.smartpatrol.live.application.LiveService;
import com.smartpatrol.live.api.LiveDtos;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.task.domain.Task;
import com.smartpatrol.task.domain.TaskAiEvent;
import com.smartpatrol.task.domain.TaskCommandAudit;
import com.smartpatrol.task.domain.TaskStatus;
import com.smartpatrol.task.domain.TaskStatusAudit;
import com.smartpatrol.task.domain.StreamHeartbeat;
import com.smartpatrol.task.domain.TaskStatusReport;
import com.smartpatrol.shared.realtime.TaskWebSocketBroadcaster;
import com.smartpatrol.task.api.TaskDtos;
import com.smartpatrol.task.api.TaskExtraDtos;
import com.smartpatrol.fleet.domain.Device;
import com.smartpatrol.fleet.domain.DeviceAsset;
import com.smartpatrol.fleet.infrastructure.DeviceAssetMapper;
import com.smartpatrol.fleet.infrastructure.DeviceMapper;
import com.smartpatrol.mqtt.domain.MqttFlysafeLicense;
import com.smartpatrol.mqtt.infrastructure.MqttFlysafeLicenseMapper;
import com.smartpatrol.mqtt.domain.MqttFlightAreaDroneLocation;
import com.smartpatrol.mqtt.domain.MqttFlightAreaFile;
import com.smartpatrol.mqtt.infrastructure.MqttFlightAreaDroneLocationMapper;
import com.smartpatrol.mqtt.infrastructure.MqttFlightAreaFileMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartpatrol.task.infrastructure.TaskMapper;
import com.smartpatrol.task.infrastructure.StreamHeartbeatMapper;
import com.smartpatrol.task.infrastructure.TaskAiEventMapper;
import com.smartpatrol.task.infrastructure.TaskCommandAuditMapper;
import com.smartpatrol.task.infrastructure.TaskStatusReportMapper;
import com.smartpatrol.task.infrastructure.TaskStatusAuditMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import cn.dev33.satoken.stp.StpUtil;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskService {
    private static final int COMMAND_AUDIT_LIMIT = 200;
    private static final int AI_EVENT_LIMIT = 200;
    private static final int STREAM_HEARTBEAT_WINDOW_SECONDS = 30;
    private static final int AI_DEDUP_WINDOW_SECONDS = 60;
    private static final long DEFAULT_STREAM_EXPIRE_SECONDS = 600L;
    private static final int COMMAND_HISTORY_LIMIT = 500;

    private final TaskMapper taskMapper;
    private final TaskCommandAuditMapper commandAuditMapper;
    private final StreamHeartbeatMapper streamHeartbeatMapper;
    private final TaskAiEventMapper taskAiEventMapper;
    private final TaskStatusReportMapper taskStatusReportMapper;
    private final TaskStatusAuditMapper taskStatusAuditMapper;
    private final DeviceMapper deviceMapper;
    private final DeviceAssetMapper deviceAssetMapper;
    private final MqttFlysafeLicenseMapper flysafeLicenseMapper;
    private final MqttFlightAreaFileMapper flightAreaFileMapper;
    private final MqttFlightAreaDroneLocationMapper flightAreaDroneLocationMapper;
    private final TaskWebSocketBroadcaster broadcaster;
    private final LiveService liveService;
    private final String streamBaseUrl;
    private final String streamSigningSecret;
    private final long streamExpireSeconds;
    private final int commandMaxRetries;
    private final long commandTimeoutSeconds;
    private final long metricsWindowSeconds;
    private final double sloSuccessRate;
    private final double sloTimeoutRate;
    private final boolean commandPermissionEnabled;
    private final boolean flysafePrecheckEnabled;
    private final boolean flysafePrecheckRequireData;
    private final boolean flightAreaPrecheckEnabled;
    private final boolean flightAreaRequireSync;
    private final long flightAreaConflictWindowSeconds;

    private final Map<Long, Map<String, Instant>> lastCommandAt = new ConcurrentHashMap<>();
    private final Map<String, PendingCommand> pendingCommands = new ConcurrentHashMap<>();
    private final Map<Long, List<CommandResult>> commandHistory = new ConcurrentHashMap<>();

    public TaskService(
        TaskMapper taskMapper,
        TaskCommandAuditMapper commandAuditMapper,
        StreamHeartbeatMapper streamHeartbeatMapper,
        TaskAiEventMapper taskAiEventMapper,
        TaskStatusReportMapper taskStatusReportMapper,
        TaskStatusAuditMapper taskStatusAuditMapper,
        DeviceMapper deviceMapper,
        DeviceAssetMapper deviceAssetMapper,
        MqttFlysafeLicenseMapper flysafeLicenseMapper,
        MqttFlightAreaFileMapper flightAreaFileMapper,
        MqttFlightAreaDroneLocationMapper flightAreaDroneLocationMapper,
        TaskWebSocketBroadcaster broadcaster,
        LiveService liveService,
        @Value("${stream.base-url:}") String streamBaseUrl,
        @Value("${stream.signing-secret:}") String streamSigningSecret,
        @Value("${stream.signing-expire-seconds:600}") long streamExpireSeconds,
        @Value("${command.max-retries:2}") int commandMaxRetries,
        @Value("${command.timeout-seconds:20}") long commandTimeoutSeconds,
        @Value("${command.metrics.window-seconds:300}") long metricsWindowSeconds,
        @Value("${command.slo.success-rate:0.95}") double sloSuccessRate,
        @Value("${command.slo.timeout-rate:0.05}") double sloTimeoutRate,
        @Value("${command.permission-enabled:false}") boolean commandPermissionEnabled,
        @Value("${mqtt.flysafe.precheck.enabled:true}") boolean flysafePrecheckEnabled,
        @Value("${mqtt.flysafe.precheck.require-data:false}") boolean flysafePrecheckRequireData,
        @Value("${mqtt.flight-area.precheck.enabled:true}") boolean flightAreaPrecheckEnabled,
        @Value("${mqtt.flight-area.precheck.require-sync:false}") boolean flightAreaRequireSync,
        @Value("${mqtt.flight-area.precheck.window-seconds:300}") long flightAreaConflictWindowSeconds
    ) {
        this.taskMapper = taskMapper;
        this.commandAuditMapper = commandAuditMapper;
        this.streamHeartbeatMapper = streamHeartbeatMapper;
        this.taskAiEventMapper = taskAiEventMapper;
        this.taskStatusReportMapper = taskStatusReportMapper;
        this.taskStatusAuditMapper = taskStatusAuditMapper;
        this.deviceMapper = deviceMapper;
        this.deviceAssetMapper = deviceAssetMapper;
        this.flysafeLicenseMapper = flysafeLicenseMapper;
        this.flightAreaFileMapper = flightAreaFileMapper;
        this.flightAreaDroneLocationMapper = flightAreaDroneLocationMapper;
        this.broadcaster = broadcaster;
        this.liveService = liveService;
        this.streamBaseUrl = streamBaseUrl;
        this.streamSigningSecret = streamSigningSecret;
        this.streamExpireSeconds = streamExpireSeconds <= 0 ? DEFAULT_STREAM_EXPIRE_SECONDS : streamExpireSeconds;
        this.commandMaxRetries = Math.max(commandMaxRetries, 0);
        this.commandTimeoutSeconds = Math.max(commandTimeoutSeconds, 5);
        this.metricsWindowSeconds = Math.max(metricsWindowSeconds, 60);
        this.sloSuccessRate = sloSuccessRate;
        this.sloTimeoutRate = sloTimeoutRate;
        this.commandPermissionEnabled = commandPermissionEnabled;
        this.flysafePrecheckEnabled = flysafePrecheckEnabled;
        this.flysafePrecheckRequireData = flysafePrecheckRequireData;
        this.flightAreaPrecheckEnabled = flightAreaPrecheckEnabled;
        this.flightAreaRequireSync = flightAreaRequireSync;
        this.flightAreaConflictWindowSeconds = Math.max(flightAreaConflictWindowSeconds, 30);
    }

    public List<Task> list(Long planId) {
        return list(planId, null, null);
    }

    public IPage<Task> page(Long planId, long page, long size) {
        return page(planId, null, null, page, size);
    }

    public List<Task> list(Long planId, String status, Long deviceId) {
        LambdaQueryWrapper<Task> wrapper = buildWrapper(planId, status, deviceId);
        return taskMapper.selectList(wrapper);
    }

    public IPage<Task> page(Long planId, String status, Long deviceId, long page, long size) {
        Page<Task> pager = new Page<>(page, size);
        LambdaQueryWrapper<Task> wrapper = buildWrapper(planId, status, deviceId);
        return taskMapper.selectPage(pager, wrapper);
    }

    public Task get(Long id) {
        Task task = taskMapper.selectById(id);
        if (task == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Task not found", String.valueOf(id));
        }
        return task;
    }

    public List<TaskExtraDtos.TaskStatusAuditResponse> statusAudits(Long id) {
        get(id);
        Page<TaskStatusAudit> page = new Page<>(1, 200);
        taskStatusAuditMapper.selectPage(
            page,
            new LambdaQueryWrapper<TaskStatusAudit>()
                .eq(TaskStatusAudit::getTaskId, id)
                .orderByDesc(TaskStatusAudit::getReportedAt)
                .orderByDesc(TaskStatusAudit::getCreatedAt)
        );
        return page.getRecords().stream()
            .map(TaskExtraDtos.TaskStatusAuditResponse::from)
            .collect(Collectors.toList());
    }

    @Transactional
    public Task start(Long id) {
        Task task = get(id);
        if (task.getStatus() != TaskStatus.CREATED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Task cannot be started", task.getStatus().name());
        }
        enforceFlysafePrecheck(task);
        enforceFlightAreaPrecheck(task);
        TaskStatus before = task.getStatus();
        task.setStatus(TaskStatus.RUNNING);
        task.setStartedAt(Instant.now());
        taskMapper.updateById(task);
        recordStatusAudit(task, before, task.getStatus(), "START", null, null, null, null);
        broadcaster.broadcast("task.status", TaskDtos.TaskResponse.from(task));
        return task;
    }

    @Transactional
    public Task cancel(Long id) {
        Task task = get(id);
        if (task.getStatus() == TaskStatus.COMPLETED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Task cannot be cancelled", task.getStatus().name());
        }
        TaskStatus before = task.getStatus();
        task.setStatus(TaskStatus.CANCELLED);
        taskMapper.updateById(task);
        recordStatusAudit(task, before, task.getStatus(), "CANCEL", null, null, null, null);
        broadcaster.broadcast("task.status", TaskDtos.TaskResponse.from(task));
        return task;
    }

    @Transactional
    public Task complete(Long id) {
        Task task = get(id);
        if (task.getStatus() != TaskStatus.RUNNING && task.getStatus() != TaskStatus.SUSPENDED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Task cannot be completed", task.getStatus().name());
        }
        TaskStatus before = task.getStatus();
        task.setStatus(TaskStatus.COMPLETED);
        task.setCompletedAt(Instant.now());
        taskMapper.updateById(task);
        recordStatusAudit(task, before, task.getStatus(), "COMPLETE", null, null, null, null);
        broadcaster.broadcast("task.status", TaskDtos.TaskResponse.from(task));
        return task;
    }

    @Transactional
    public Task suspend(Long id, TaskExtraDtos.TaskSuspendRequest request) {
        Task task = get(id);
        if (task.getStatus() != TaskStatus.RUNNING) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Task cannot be suspended", task.getStatus().name());
        }
        enforcePermission();
        TaskStatus before = task.getStatus();
        task.setStatus(TaskStatus.SUSPENDED);
        taskMapper.updateById(task);
        recordStatusAudit(task, before, task.getStatus(), "SUSPEND",
            request == null ? null : request.reason(),
            request == null ? null : request.note(),
            "MANUAL",
            Instant.now()
        );
        broadcaster.broadcast("task.status", TaskDtos.TaskResponse.from(task));
        return task;
    }

    @Transactional
    public Task resume(Long id, TaskExtraDtos.TaskResumeRequest request) {
        Task task = get(id);
        if (task.getStatus() != TaskStatus.SUSPENDED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Task cannot be resumed", task.getStatus().name());
        }
        enforcePermission();
        TaskStatus before = task.getStatus();
        task.setStatus(TaskStatus.RUNNING);
        if (task.getStartedAt() == null) {
            task.setStartedAt(Instant.now());
        }
        taskMapper.updateById(task);
        recordStatusAudit(task, before, task.getStatus(), "RESUME",
            null,
            request == null ? null : request.note(),
            "MANUAL",
            Instant.now()
        );
        broadcaster.broadcast("task.status", TaskDtos.TaskResponse.from(task));
        return task;
    }

    @Transactional
    public Task emergency(Long id, TaskExtraDtos.TaskEmergencyRequest request) {
        Task task = get(id);
        if (task.getStatus() == TaskStatus.COMPLETED) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Task cannot be marked emergency", task.getStatus().name());
        }
        enforcePermission();
        TaskStatus before = task.getStatus();
        task.setStatus(TaskStatus.EMERGENCY);
        taskMapper.updateById(task);
        String reason = request == null ? null : request.reason();
        String note = request == null ? null : request.note();
        recordStatusAudit(task, before, task.getStatus(), "EMERGENCY", reason, note, "MANUAL", Instant.now());
        Map<String, Object> event = Map.of(
            "taskId", task.getId(),
            "deviceId", task.getDeviceId(),
            "level", request == null || request.level() == null ? "HIGH" : request.level(),
            "reason", reason,
            "note", note,
            "timestamp", Instant.now().toString()
        );
        broadcaster.broadcast("task.emergency", event);
        broadcaster.broadcast("task.status", TaskDtos.TaskResponse.from(task));
        return task;
    }

    @Transactional
    public TaskExtraDtos.TaskForceStatusResponse forceStatus(Long id, TaskExtraDtos.TaskForceStatusRequest request) {
        if (request == null || request.status() == null || request.status().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Target status required", null);
        }
        Task task = get(id);
        TaskStatus target;
        try {
            target = TaskStatus.valueOf(request.status().trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid task status", request.status());
        }
        TaskStatus before = task.getStatus();
        if (before == target) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Task already in status", target.name());
        }
        enforcePermission();
        applyManualTransition(task, target);
        taskMapper.updateById(task);
        recordStatusAudit(task, before, task.getStatus(), "FORCE", request.reason(), request.note(), "MANUAL", Instant.now());
        broadcaster.broadcast("task.status", TaskDtos.TaskResponse.from(task));
        return new TaskExtraDtos.TaskForceStatusResponse(before.name(), task.getStatus().name(), request.reason(), Instant.now());
    }

    public Task createFromPlan(Plan plan) {
        Task task = new Task();
        task.setPlanId(plan.getId());
        task.setDeviceId(plan.getDeviceId());
        task.setName(plan.getName());
        task.setStatus(TaskStatus.CREATED);
        taskMapper.insert(task);
        Task saved = task;
        broadcaster.broadcast("task.status", TaskDtos.TaskResponse.from(saved));
        return saved;
    }

    public TaskExtraDtos.TaskSummaryResponse summary(Long id) {
        Task task = get(id);
        int progress = switch (task.getStatus()) {
            case CREATED -> 0;
            case RUNNING -> 50;
            case SUSPENDED -> 50;
            case EMERGENCY -> 0;
            case COMPLETED -> 100;
            case CANCELLED, FAILED -> 0;
        };
        return TaskExtraDtos.TaskSummaryResponse.from(task, progress);
    }

    public List<TaskExtraDtos.StreamInfoResponse> streams(Long id) {
        Task task = get(id);
        return List.of("airport", "uav").stream()
            .map(type -> {
                StreamStatsSnapshot stats = loadStreamStats(task.getId(), type);
                String status = isStreamLive(task, stats.lastHeartbeatAt()) ? "LIVE" : "IDLE";
                String url = resolveStreamUrl(task, type);
                return new TaskExtraDtos.StreamInfoResponse(type, status, url, stats.lastLatencyMs());
            })
            .collect(Collectors.toList());
    }

    public TaskExtraDtos.TaskControlResponse control(Long id, TaskExtraDtos.TaskControlRequest request) {
        if (request == null || request.command() == null || request.command().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Command is required", null);
        }
        TaskCommandPolicy policy = TaskCommandPolicy.of(request.command());
        if (policy == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Unsupported command", request.command());
        }
        Task task = get(id);
        enforcePermission();
        checkTimeouts(task.getId());
        enforceCommandState(task, policy);
        enforceRateLimit(task.getId(), policy);
        TaskCommandAudit audit = new TaskCommandAudit();
        audit.setTaskId(task.getId());
        audit.setCommand(request.command());
        audit.setNote(request.note());
        audit.setStatus("ACCEPTED");
        audit.setCommandedAt(Instant.now());
        commandAuditMapper.insert(audit);
        String commandId = audit.getId() == null ? null : audit.getId().toString();
        registerPending(commandId, task.getId(), policy.command, request.note(), 0);
        Map<String, Object> event = Map.of(
            "commandId", commandId,
            "taskId", task.getId(),
            "command", request.command(),
            "note", request.note(),
            "timestamp", Instant.now().toString()
        );
        broadcaster.broadcast("task.command", event);
        return new TaskExtraDtos.TaskControlResponse(commandId, request.command(), "ACCEPTED", Instant.now());
    }

    public List<TaskExtraDtos.TaskCommandAuditResponse> commandAudits(Long id) {
        get(id);
        checkTimeouts(id);
        Page<TaskCommandAudit> page = new Page<>(1, COMMAND_AUDIT_LIMIT);
        commandAuditMapper.selectPage(
            page,
            new LambdaQueryWrapper<TaskCommandAudit>()
                .eq(TaskCommandAudit::getTaskId, id)
                .orderByDesc(TaskCommandAudit::getCommandedAt)
                .orderByDesc(TaskCommandAudit::getCreatedAt)
        );
        return page.getRecords().stream()
            .map(TaskExtraDtos.TaskCommandAuditResponse::from)
            .collect(Collectors.toList());
    }

    public TaskExtraDtos.TaskCommandAckResponse acknowledge(Long id, TaskExtraDtos.TaskCommandAckRequest request) {
        Task task = get(id);
        enforcePermission();
        checkTimeouts(task.getId());
        if (request == null || request.commandId() == null || request.commandId().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "CommandId is required", null);
        }
        PendingCommand pending = pendingCommands.remove(request.commandId());
        if (pending == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Pending command not found", request.commandId());
        }
        Instant ackTime = request.timestamp() == null ? Instant.now() : request.timestamp();
        long latencyMs = Math.max(0, Duration.between(pending.acceptedAt(), ackTime).toMillis());
        String status = normalizeCommandStatus(request.status());
        updateAuditStatus(request.commandId(), status);
        appendHistory(task.getId(), new CommandResult(status, latencyMs, pending.retryCount(), ackTime));

        Map<String, Object> event = Map.of(
            "commandId", request.commandId(),
            "taskId", task.getId(),
            "deviceId", task.getDeviceId(),
            "commandType", pending.command(),
            "status", status.toLowerCase(),
            "message", request.message(),
            "timestamp", ackTime.toString()
        );
        broadcaster.broadcast("command.result", event);
        return new TaskExtraDtos.TaskCommandAckResponse(
            request.commandId(),
            status,
            latencyMs,
            pending.retryCount(),
            ackTime
        );
    }

    public TaskExtraDtos.StreamHeartbeatResponse heartbeat(Long id, TaskExtraDtos.StreamHeartbeatRequest request) {
        if (request == null || request.type() == null || request.type().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Stream type is required", null);
        }
        Task task = get(id);
        StreamHeartbeat heartbeat = new StreamHeartbeat();
        heartbeat.setTaskId(task.getId());
        heartbeat.setStreamType(request.type());
        heartbeat.setLatencyMs(request.latencyMs());
        heartbeat.setStutter(Boolean.TRUE.equals(request.stutter()));
        heartbeat.setRecordedAt(Instant.now());
        streamHeartbeatMapper.insert(heartbeat);
        StreamStatsSnapshot stats = loadStreamStats(task.getId(), request.type());
        return new TaskExtraDtos.StreamHeartbeatResponse(
            request.type(),
            isStreamLive(task, stats.lastHeartbeatAt()) ? "LIVE" : "IDLE",
            stats.lastLatencyMs(),
            stats.lastHeartbeatAt()
        );
    }

    public List<TaskExtraDtos.StreamStatsResponse> streamStats(Long id) {
        get(id);
        return List.of("airport", "uav").stream()
            .map(type -> {
                StreamStatsSnapshot stats = loadStreamStats(id, type);
                return new TaskExtraDtos.StreamStatsResponse(
                    type,
                    stats.heartbeatCount(),
                    stats.lastLatencyMs(),
                    stats.stutterCount(),
                    stats.lastHeartbeatAt()
                );
            })
            .collect(Collectors.toList());
    }

    public TaskExtraDtos.CommandMetricsResponse commandMetrics(Long id) {
        get(id);
        enforcePermission();
        checkTimeouts(id);
        Instant cutoff = Instant.now().minusSeconds(metricsWindowSeconds);
        List<CommandResult> history = commandHistory.getOrDefault(id, List.of());
        List<CommandResult> window = history.stream()
            .filter(result -> result.timestamp().isAfter(cutoff))
            .collect(Collectors.toList());
        long total = window.size();
        long success = window.stream().filter(result -> "EXECUTED".equals(result.status())).count();
        long failed = window.stream().filter(result -> "FAILED".equals(result.status()) || "REJECTED".equals(result.status())).count();
        long timeout = window.stream().filter(result -> "TIMEOUT".equals(result.status())).count();
        long retries = window.stream().mapToLong(CommandResult::retryCount).sum();
        long latencySum = window.stream()
            .filter(result -> result.latencyMs() != null)
            .mapToLong(CommandResult::latencyMs)
            .sum();
        long latencyCount = window.stream().filter(result -> result.latencyMs() != null).count();
        Double successRate = total == 0 ? null : (double) success / total;
        Double timeoutRate = total == 0 ? null : (double) timeout / total;
        Long avgLatency = latencyCount == 0 ? null : latencySum / latencyCount;
        boolean sloBreached = (successRate != null && successRate < sloSuccessRate)
            || (timeoutRate != null && timeoutRate > sloTimeoutRate);
        return new TaskExtraDtos.CommandMetricsResponse(
            total,
            success,
            failed,
            timeout,
            retries,
            successRate,
            timeoutRate,
            avgLatency,
            sloBreached
        );
    }

    public TaskExtraDtos.TaskStatusReportResponse reportStatus(Long id, TaskExtraDtos.TaskStatusReportRequest request) {
        Task task = get(id);
        String source = request == null || request.source() == null ? "DJI" : request.source();
        String sourceStatus = request == null ? null : request.sourceStatus();
        String stage = request == null ? null : request.stage();
        String message = request == null ? null : request.message();
        Instant reportedAt = request == null || request.reportedAt() == null ? Instant.now() : request.reportedAt();
        TaskStatus mapped = mapExternalStatus(sourceStatus, stage);
        TaskStatus previous = task.getStatus();
        boolean updated = false;
        if (mapped != null && isTransitionAllowed(previous, mapped)) {
            task.setStatus(mapped);
            if (mapped == TaskStatus.RUNNING && task.getStartedAt() == null) {
                task.setStartedAt(Instant.now());
            }
            if (mapped == TaskStatus.COMPLETED && task.getCompletedAt() == null) {
                task.setCompletedAt(Instant.now());
            }
            taskMapper.updateById(task);
            recordStatusAudit(task, previous, mapped, "STATUS_REPORT", null, message, source, reportedAt);
            broadcaster.broadcast("task.status", TaskDtos.TaskResponse.from(task));
            updated = true;
        }
        TaskStatusReport report = new TaskStatusReport();
        report.setTaskId(task.getId());
        report.setSource(source);
        report.setSourceStatus(sourceStatus);
        report.setMappedStatus(mapped == null ? null : mapped.name());
        report.setStage(stage);
        report.setMessage(message);
        report.setReportedAt(reportedAt);
        taskStatusReportMapper.insert(report);
        return new TaskExtraDtos.TaskStatusReportResponse(
            report.getId() == null ? null : report.getId().toString(),
            previous == null ? null : previous.name(),
            mapped == null ? null : mapped.name(),
            updated,
            Instant.now()
        );
    }

    public List<TaskExtraDtos.TaskStatusReportResponse> statusReports(Long id) {
        get(id);
        Page<TaskStatusReport> page = new Page<>(1, 100);
        taskStatusReportMapper.selectPage(
            page,
            new LambdaQueryWrapper<TaskStatusReport>()
                .eq(TaskStatusReport::getTaskId, id)
                .orderByDesc(TaskStatusReport::getReportedAt)
                .orderByDesc(TaskStatusReport::getCreatedAt)
        );
        return page.getRecords().stream()
            .map(report -> new TaskExtraDtos.TaskStatusReportResponse(
                report.getId() == null ? null : report.getId().toString(),
                null,
                report.getMappedStatus(),
                false,
                report.getReportedAt() == null ? report.getCreatedAt() : report.getReportedAt()
            ))
            .collect(Collectors.toList());
    }

    public TaskExtraDtos.StreamSignResponse signStream(Long id, TaskExtraDtos.StreamSignRequest request) {
        Task task = get(id);
        String type = request == null || request.type() == null || request.type().isBlank()
            ? "uav"
            : request.type();
        long expiresIn = request == null || request.expiresInSeconds() == null
            ? streamExpireSeconds
            : request.expiresInSeconds();
        long finalExpires = expiresIn <= 0 ? streamExpireSeconds : expiresIn;
        Instant expiresAt = Instant.now().plusSeconds(finalExpires);
        String url = buildSignedStreamUrl(task.getId(), type, finalExpires);
        return new TaskExtraDtos.StreamSignResponse(type, url, expiresAt);
    }

    public List<TaskExtraDtos.AiEventResponse> aiEvents(Long id) {
        get(id);
        Page<TaskAiEvent> page = new Page<>(1, AI_EVENT_LIMIT);
        taskAiEventMapper.selectPage(
            page,
            new LambdaQueryWrapper<TaskAiEvent>()
                .eq(TaskAiEvent::getTaskId, id)
                .orderByDesc(TaskAiEvent::getDetectedAt)
                .orderByDesc(TaskAiEvent::getCreatedAt)
        );
        return page.getRecords().stream()
            .map(TaskExtraDtos.AiEventResponse::from)
            .collect(Collectors.toList());
    }

    public TaskExtraDtos.AiEventResponse createAiEvent(Long id, TaskExtraDtos.CreateAiEventRequest request) {
        Task task = get(id);
        String label = request == null || request.label() == null || request.label().isBlank()
            ? "未命名识别"
            : request.label();
        Instant threshold = Instant.now().minusSeconds(AI_DEDUP_WINDOW_SECONDS);
        Page<TaskAiEvent> page = new Page<>(1, 1);
        taskAiEventMapper.selectPage(
            page,
            new LambdaQueryWrapper<TaskAiEvent>()
                .eq(TaskAiEvent::getTaskId, task.getId())
                .eq(TaskAiEvent::getLabel, label)
                .ge(TaskAiEvent::getDetectedAt, threshold)
                .orderByDesc(TaskAiEvent::getDetectedAt)
        );
        if (!page.getRecords().isEmpty()) {
            return TaskExtraDtos.AiEventResponse.from(page.getRecords().get(0));
        }
        TaskAiEvent event = new TaskAiEvent();
        event.setTaskId(task.getId());
        event.setLabel(label);
        event.setConfidence(request == null ? null : request.confidence());
        event.setDetectedAt(Instant.now());
        taskAiEventMapper.insert(event);
        TaskExtraDtos.AiEventResponse response = TaskExtraDtos.AiEventResponse.from(event);
        Map<String, Object> payload = Map.of(
            "taskId", task.getId(),
            "id", response.id(),
            "label", response.label(),
            "confidence", response.confidence(),
            "timestamp", response.timestamp().toString()
        );
        broadcaster.broadcast("ai.event", payload);
        return response;
    }

    private boolean isStreamLive(Task task, Instant lastAt) {
        if (lastAt == null) {
            return false;
        }
        Instant threshold = Instant.now().minusSeconds(STREAM_HEARTBEAT_WINDOW_SECONDS);
        return TaskStatus.RUNNING.equals(task.getStatus()) && lastAt.isAfter(threshold);
    }

    private TaskStatus mapExternalStatus(String sourceStatus, String stage) {
        if (sourceStatus == null && stage == null) {
            return null;
        }
        String status = sourceStatus == null ? "" : sourceStatus.trim().toUpperCase();
        String stageValue = stage == null ? "" : stage.trim().toUpperCase();
        if (stageValue.contains("TAKEOFF") || stageValue.contains("EXECUTING") || stageValue.contains("IN_PROGRESS")) {
            return TaskStatus.RUNNING;
        }
        if (stageValue.contains("SUSPEND") || stageValue.contains("PAUSE") || stageValue.contains("HOLD")) {
            return TaskStatus.SUSPENDED;
        }
        if (stageValue.contains("EMERGENCY") || stageValue.contains("ALARM")) {
            return TaskStatus.EMERGENCY;
        }
        if (stageValue.contains("LAND") || stageValue.contains("COMPLETED") || stageValue.contains("FINISHED")) {
            return TaskStatus.COMPLETED;
        }
        return switch (status) {
            case "CREATED", "INIT", "PLANNED", "SCHEDULED" -> TaskStatus.CREATED;
            case "EXECUTING", "IN_PROGRESS", "RUNNING", "FLYING" -> TaskStatus.RUNNING;
            case "SUSPENDED", "PAUSED", "HOLD" -> TaskStatus.SUSPENDED;
            case "EMERGENCY", "ALARM" -> TaskStatus.EMERGENCY;
            case "COMPLETED", "FINISHED", "SUCCESS" -> TaskStatus.COMPLETED;
            case "CANCELLED", "CANCELED", "ABORTED" -> TaskStatus.CANCELLED;
            case "FAILED", "ERROR" -> TaskStatus.FAILED;
            default -> null;
        };
    }

    private void recordStatusAudit(
        Task task,
        TaskStatus before,
        TaskStatus after,
        String action,
        String reason,
        String message,
        String source,
        Instant reportedAt
    ) {
        if (task == null || before == null || after == null) {
            return;
        }
        TaskStatusAudit audit = new TaskStatusAudit();
        audit.setTaskId(task.getId());
        audit.setAction(action);
        audit.setBeforeStatus(before.name());
        audit.setAfterStatus(after.name());
        audit.setOperator(resolveOperator());
        audit.setSource(source);
        audit.setReason(trimMessage(reason));
        audit.setMessage(trimMessage(message));
        audit.setReportedAt(reportedAt);
        taskStatusAuditMapper.insert(audit);
    }

    private String resolveOperator() {
        try {
            if (StpUtil.isLogin()) {
                return StpUtil.getLoginIdAsString();
            }
        } catch (Exception ignored) {
            // ignore auth context issues
        }
        return "SYSTEM";
    }

    private void applyManualTransition(Task task, TaskStatus target) {
        task.setStatus(target);
        if (target == TaskStatus.CREATED) {
            task.setStartedAt(null);
            task.setCompletedAt(null);
        } else if (target == TaskStatus.RUNNING) {
            if (task.getStartedAt() == null) {
                task.setStartedAt(Instant.now());
            }
            task.setCompletedAt(null);
        } else if (target == TaskStatus.SUSPENDED) {
            if (task.getStartedAt() == null) {
                task.setStartedAt(Instant.now());
            }
            task.setCompletedAt(null);
        } else if (target == TaskStatus.EMERGENCY) {
            if (task.getStartedAt() == null) {
                task.setStartedAt(Instant.now());
            }
        } else if (target == TaskStatus.COMPLETED) {
            if (task.getCompletedAt() == null) {
                task.setCompletedAt(Instant.now());
            }
        }
    }

    private String trimMessage(String message) {
        if (message == null) {
            return null;
        }
        String trimmed = message.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() <= 240) {
            return trimmed;
        }
        return trimmed.substring(0, 240);
    }

    private boolean isTransitionAllowed(TaskStatus current, TaskStatus target) {
        if (current == null || target == null) {
            return false;
        }
        if (current == target) {
            return false;
        }
        return ALLOWED_TRANSITIONS.getOrDefault(current, List.of()).contains(target);
    }

    private static final Map<TaskStatus, List<TaskStatus>> ALLOWED_TRANSITIONS = Map.of(
        TaskStatus.CREATED, List.of(TaskStatus.RUNNING, TaskStatus.CANCELLED, TaskStatus.FAILED),
        TaskStatus.RUNNING, List.of(TaskStatus.SUSPENDED, TaskStatus.EMERGENCY, TaskStatus.COMPLETED, TaskStatus.CANCELLED, TaskStatus.FAILED),
        TaskStatus.SUSPENDED, List.of(TaskStatus.RUNNING, TaskStatus.CANCELLED, TaskStatus.FAILED),
        TaskStatus.EMERGENCY, List.of(TaskStatus.CANCELLED, TaskStatus.FAILED),
        TaskStatus.COMPLETED, List.of(),
        TaskStatus.CANCELLED, List.of(),
        TaskStatus.FAILED, List.of()
    );

    private void enforceCommandState(Task task, TaskCommandPolicy policy) {
        if (!policy.requiresRunning) {
            return;
        }
        if (task.getStatus() != TaskStatus.RUNNING) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Task must be running", task.getStatus().name());
        }
    }

    private void enforcePermission() {
        if (!commandPermissionEnabled) {
            return;
        }
        StpUtil.checkPermission("task.manage");
    }

    private void enforceRateLimit(Long taskId, TaskCommandPolicy policy) {
        Map<String, Instant> lastByCommand = lastCommandAt.computeIfAbsent(taskId, key -> new ConcurrentHashMap<>());
        Instant now = Instant.now();
        Instant last = lastByCommand.get(policy.command);
        if (last != null && Duration.between(last, now).getSeconds() < policy.minIntervalSeconds) {
            throw new ApiException(ErrorCode.RATE_LIMITED, "Command rate limited", policy.command);
        }
        lastByCommand.put(policy.command, now);
    }

    private void registerPending(String commandId, Long taskId, String command, String note, int retryCount) {
        if (commandId == null) {
            return;
        }
        pendingCommands.put(commandId, new PendingCommand(taskId, command, note, Instant.now(), retryCount));
    }

    private void checkTimeouts(Long taskId) {
        Instant now = Instant.now();
        List<String> timedOut = new ArrayList<>();
        for (Map.Entry<String, PendingCommand> entry : pendingCommands.entrySet()) {
            PendingCommand pending = entry.getValue();
            if (!pending.taskId().equals(taskId)) {
                continue;
            }
            long elapsed = Duration.between(pending.acceptedAt(), now).getSeconds();
            if (elapsed <= commandTimeoutSeconds) {
                continue;
            }
            timedOut.add(entry.getKey());
            updateAuditStatus(entry.getKey(), "TIMEOUT");
            appendHistory(taskId, new CommandResult("TIMEOUT", commandTimeoutSeconds * 1000, pending.retryCount(), now));
            if (pending.retryCount() < commandMaxRetries) {
                retryCommand(pending);
            }
        }
        timedOut.forEach(pendingCommands::remove);
    }

    private void retryCommand(PendingCommand pending) {
        TaskCommandPolicy policy = TaskCommandPolicy.of(pending.command());
        if (policy == null || !policy.retryable) {
            return;
        }
        TaskCommandAudit audit = new TaskCommandAudit();
        audit.setTaskId(pending.taskId());
        audit.setCommand(pending.command());
        audit.setNote(pending.note());
        audit.setStatus("RETRY");
        audit.setCommandedAt(Instant.now());
        commandAuditMapper.insert(audit);
        String commandId = audit.getId() == null ? null : audit.getId().toString();
        registerPending(commandId, pending.taskId(), pending.command(), pending.note(), pending.retryCount() + 1);
        Map<String, Object> event = Map.of(
            "commandId", commandId,
            "taskId", pending.taskId(),
            "command", pending.command(),
            "note", pending.note(),
            "timestamp", Instant.now().toString(),
            "retry", pending.retryCount() + 1
        );
        broadcaster.broadcast("task.command", event);
    }

    private void appendHistory(Long taskId, CommandResult result) {
        List<CommandResult> list = commandHistory.computeIfAbsent(taskId, key -> new ArrayList<>());
        synchronized (list) {
            list.add(0, result);
            if (list.size() > COMMAND_HISTORY_LIMIT) {
                list.subList(COMMAND_HISTORY_LIMIT, list.size()).clear();
            }
        }
    }

    private void updateAuditStatus(String commandId, String status) {
        try {
            Long id = Long.parseLong(commandId);
            TaskCommandAudit audit = commandAuditMapper.selectById(id);
            if (audit != null) {
                audit.setStatus(status);
                commandAuditMapper.updateById(audit);
            }
        } catch (NumberFormatException ignored) {
            // ignore invalid commandId
        }
    }

    private String normalizeCommandStatus(String status) {
        if (status == null || status.isBlank()) {
            return "EXECUTED";
        }
        String value = status.trim().toUpperCase();
        return switch (value) {
            case "ACCEPTED", "REJECTED", "EXECUTED", "FAILED", "TIMEOUT" -> value;
            default -> "EXECUTED";
        };
    }

    private void enforceFlysafePrecheck(Task task) {
        if (!flysafePrecheckEnabled || task == null || task.getDeviceId() == null) {
            return;
        }
        Device device = deviceMapper.selectById(task.getDeviceId());
        if (device == null || device.getSerialNumber() == null || device.getSerialNumber().isBlank()) {
            return;
        }
        String gatewaySn = resolveGatewaySn(device);
        if (gatewaySn == null || gatewaySn.isBlank()) {
            return;
        }
        MqttFlysafeLicense latest = flysafeLicenseMapper.selectOne(
            new LambdaQueryWrapper<MqttFlysafeLicense>()
                .eq(MqttFlysafeLicense::getGatewaySn, gatewaySn)
                .orderByDesc(MqttFlysafeLicense::getReportedAt)
                .orderByDesc(MqttFlysafeLicense::getCreatedAt)
                .last("limit 1")
        );
        if (latest == null) {
            if (flysafePrecheckRequireData) {
                throw new ApiException(ErrorCode.INVALID_STATE, "Flysafe config not synced", gatewaySn);
            }
            return;
        }
        if (Boolean.FALSE.equals(latest.getConsistence())) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Flysafe config inconsistent", gatewaySn);
        }
        Instant now = Instant.now();
        MqttFlysafeLicense expired = flysafeLicenseMapper.selectOne(
            new LambdaQueryWrapper<MqttFlysafeLicense>()
                .eq(MqttFlysafeLicense::getGatewaySn, gatewaySn)
                .eq(MqttFlysafeLicense::getEnabled, true)
                .isNotNull(MqttFlysafeLicense::getEndTime)
                .lt(MqttFlysafeLicense::getEndTime, now)
                .orderByDesc(MqttFlysafeLicense::getEndTime)
                .last("limit 1")
        );
        if (expired != null) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Flysafe license expired", String.valueOf(expired.getLicenseId()));
        }
    }

    private String resolveGatewaySn(Device device) {
        String deviceSn = device.getSerialNumber();
        DeviceAsset asset = deviceAssetMapper.selectOne(
            new LambdaQueryWrapper<DeviceAsset>()
                .eq(DeviceAsset::getDeviceSn, deviceSn)
                .orderByDesc(DeviceAsset::getLastSeenAt)
                .last("limit 1")
        );
        if (asset != null && asset.getGatewaySn() != null && !asset.getGatewaySn().isBlank()) {
            return asset.getGatewaySn();
        }
        return deviceSn;
    }

    private void enforceFlightAreaPrecheck(Task task) {
        if (!flightAreaPrecheckEnabled || task == null || task.getDeviceId() == null) {
            return;
        }
        Device device = deviceMapper.selectById(task.getDeviceId());
        if (device == null || device.getSerialNumber() == null || device.getSerialNumber().isBlank()) {
            return;
        }
        String gatewaySn = resolveGatewaySn(device);
        if (gatewaySn == null || gatewaySn.isBlank()) {
            return;
        }
        if (flightAreaRequireSync) {
            MqttFlightAreaFile active = flightAreaFileMapper.selectOne(
                new LambdaQueryWrapper<MqttFlightAreaFile>()
                    .eq(MqttFlightAreaFile::getGatewaySn, gatewaySn)
                    .eq(MqttFlightAreaFile::getStatus, "ACTIVE")
                    .orderByDesc(MqttFlightAreaFile::getReportedAt)
                    .last("limit 1")
            );
            if (active == null) {
                throw new ApiException(ErrorCode.INVALID_STATE, "Flight area not synchronized", gatewaySn);
            }
        }
        Instant cutoff = Instant.now().minusSeconds(flightAreaConflictWindowSeconds);
        MqttFlightAreaDroneLocation conflict = flightAreaDroneLocationMapper.selectOne(
            new LambdaQueryWrapper<MqttFlightAreaDroneLocation>()
                .eq(MqttFlightAreaDroneLocation::getGatewaySn, gatewaySn)
                .eq(MqttFlightAreaDroneLocation::getIsInArea, true)
                .ge(MqttFlightAreaDroneLocation::getReportedAt, cutoff)
                .orderByDesc(MqttFlightAreaDroneLocation::getReportedAt)
                .last("limit 1")
        );
        if (conflict != null) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Flight area conflict detected", gatewaySn);
        }
    }

    private record PendingCommand(
        Long taskId,
        String command,
        String note,
        Instant acceptedAt,
        int retryCount
    ) {}

    private record CommandResult(
        String status,
        Long latencyMs,
        int retryCount,
        Instant timestamp
    ) {}

    private record TaskCommandPolicy(
        String command,
        int minIntervalSeconds,
        boolean retryable,
        boolean requiresRunning
    ) {
        private static final Map<String, TaskCommandPolicy> POLICIES = buildPolicies();

        private static Map<String, TaskCommandPolicy> buildPolicies() {
            Map<String, TaskCommandPolicy> policies = new HashMap<>();
            policies.put("pause", new TaskCommandPolicy("pause", 3, true, true));
            policies.put("resume", new TaskCommandPolicy("resume", 3, true, true));
            policies.put("return", new TaskCommandPolicy("return", 5, true, true));
            policies.put("land", new TaskCommandPolicy("land", 5, false, true));
            policies.put("gimbal.up", new TaskCommandPolicy("gimbal.up", 1, false, true));
            policies.put("gimbal.down", new TaskCommandPolicy("gimbal.down", 1, false, true));
            policies.put("camera.shot", new TaskCommandPolicy("camera.shot", 2, false, true));
            policies.put("camera.record", new TaskCommandPolicy("camera.record", 2, false, true));
            policies.put("speaker.play", new TaskCommandPolicy("speaker.play", 2, false, true));
            policies.put("voice.start", new TaskCommandPolicy("voice.start", 2, false, true));
            return policies;
        }

        public static TaskCommandPolicy of(String command) {
            if (command == null) {
                return null;
            }
            return POLICIES.get(command);
        }
    }

    private String buildSignedStreamUrl(Long taskId, String type, long expiresInSeconds) {
        if (streamBaseUrl == null || streamBaseUrl.isBlank()) {
            return null;
        }
        long expiresAt = Instant.now().plusSeconds(expiresInSeconds).getEpochSecond();
        String payload = taskId + ":" + type + ":" + expiresAt;
        String token = signPayload(payload);
        String base = streamBaseUrl.endsWith("/") ? streamBaseUrl.substring(0, streamBaseUrl.length() - 1) : streamBaseUrl;
        if (token == null) {
            return base + "/live/" + type + "?taskId=" + taskId + "&expires=" + expiresAt;
        }
        return base + "/live/" + type + "?taskId=" + taskId + "&expires=" + expiresAt + "&token=" + token;
    }

    private String signPayload(String payload) {
        if (streamSigningSecret == null || streamSigningSecret.isBlank()) {
            return null;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(streamSigningSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (Exception ex) {
            return null;
        }
    }

    private String resolveStreamUrl(Task task, String type) {
        String signedUrl = buildSignedStreamUrl(task.getId(), type, streamExpireSeconds);
        if (signedUrl != null && !signedUrl.isBlank()) {
            return signedUrl;
        }
        if (liveService == null) {
            return null;
        }
        return liveService.list(null, task.getId(), task.getDeviceId()).stream()
            .filter(session -> matchesStreamType(type, session))
            .map(LiveDtos.LiveSessionResponse::url)
            .filter(url -> url != null && !url.isBlank())
            .findFirst()
            .orElse(null);
    }

    private boolean matchesStreamType(String type, LiveDtos.LiveSessionResponse session) {
        if (session == null || session.source() == null) {
            return false;
        }
        String normalizedType = type == null ? "" : type.trim().toLowerCase();
        String normalizedSource = session.source().trim().toLowerCase();
        return normalizedType.equals(normalizedSource);
    }

    private StreamStatsSnapshot loadStreamStats(Long taskId, String type) {
        LambdaQueryWrapper<StreamHeartbeat> baseWrapper = new LambdaQueryWrapper<StreamHeartbeat>()
            .eq(StreamHeartbeat::getTaskId, taskId)
            .eq(StreamHeartbeat::getStreamType, type);
        long count = streamHeartbeatMapper.selectCount(baseWrapper);
        if (count == 0) {
            return new StreamStatsSnapshot(0, 0, null, null);
        }
        long stutterCount = streamHeartbeatMapper.selectCount(
            new LambdaQueryWrapper<StreamHeartbeat>()
                .eq(StreamHeartbeat::getTaskId, taskId)
                .eq(StreamHeartbeat::getStreamType, type)
                .eq(StreamHeartbeat::getStutter, true)
        );
        Page<StreamHeartbeat> page = new Page<>(1, 1);
        streamHeartbeatMapper.selectPage(
            page,
            new LambdaQueryWrapper<StreamHeartbeat>()
                .eq(StreamHeartbeat::getTaskId, taskId)
                .eq(StreamHeartbeat::getStreamType, type)
                .orderByDesc(StreamHeartbeat::getRecordedAt)
        );
        StreamHeartbeat latest = page.getRecords().isEmpty() ? null : page.getRecords().get(0);
        Integer latency = latest == null ? null : latest.getLatencyMs();
        Instant lastAt = latest == null ? null : latest.getRecordedAt();
        return new StreamStatsSnapshot(count, stutterCount, latency, lastAt);
    }

    private record StreamStatsSnapshot(
        long heartbeatCount,
        long stutterCount,
        Integer lastLatencyMs,
        Instant lastHeartbeatAt
    ) {}

    private LambdaQueryWrapper<Task> buildWrapper(Long planId, String status, Long deviceId) {
        LambdaQueryWrapper<Task> wrapper = new LambdaQueryWrapper<>();
        if (planId != null) {
            wrapper.eq(Task::getPlanId, planId);
        }
        if (deviceId != null) {
            wrapper.eq(Task::getDeviceId, deviceId);
        }
        if (status != null && !status.isBlank()) {
            try {
                wrapper.eq(Task::getStatus, TaskStatus.valueOf(status));
            } catch (IllegalArgumentException ex) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "Invalid task status", status);
            }
        }
        wrapper.orderByDesc(Task::getCreatedAt);
        return wrapper;
    }
}
