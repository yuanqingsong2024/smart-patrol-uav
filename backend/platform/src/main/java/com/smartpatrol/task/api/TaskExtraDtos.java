package com.smartpatrol.task.api;

import com.smartpatrol.task.domain.Task;
import com.smartpatrol.task.domain.TaskStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class TaskExtraDtos {
    public record TaskSummaryResponse(
        Long id,
        TaskStatus status,
        Integer progress,
        Long planId,
        Long deviceId,
        Instant startedAt,
        Instant completedAt,
        Instant createdAt
    ) {
        public static TaskSummaryResponse from(Task task, Integer progress) {
            return new TaskSummaryResponse(
                task.getId(),
                task.getStatus(),
                progress,
                task.getPlanId(),
                task.getDeviceId(),
                task.getStartedAt(),
                task.getCompletedAt(),
                task.getCreatedAt()
            );
        }
    }

    public record TaskControlRequest(
        String command,
        String note
    ) {}

    public record TaskControlResponse(
        String commandId,
        String command,
        String status,
        Instant timestamp
    ) {}

    public record TaskCommandAuditResponse(
        String id,
        String command,
        String note,
        String status,
        Instant timestamp
    ) {
        public static TaskCommandAuditResponse from(com.smartpatrol.task.domain.TaskCommandAudit audit) {
            return new TaskCommandAuditResponse(
                audit.getId() == null ? null : audit.getId().toString(),
                audit.getCommand(),
                audit.getNote(),
                audit.getStatus(),
                audit.getCommandedAt() == null ? audit.getCreatedAt() : audit.getCommandedAt()
            );
        }
    }

    public record StreamHeartbeatRequest(
        String type,
        Integer latencyMs,
        Boolean stutter
    ) {}

    public record StreamHeartbeatResponse(
        String type,
        String status,
        Integer latencyMs,
        Instant timestamp
    ) {}

    public record StreamStatsResponse(
        String type,
        long heartbeatCount,
        Integer lastLatencyMs,
        long stutterCount,
        Instant lastHeartbeatAt
    ) {}

    public record TaskCommandAckRequest(
        String commandId,
        String status,
        String message,
        Instant timestamp
    ) {}

    public record TaskCommandAckResponse(
        String commandId,
        String status,
        Long latencyMs,
        Integer retryCount,
        Instant timestamp
    ) {}

    public record CommandMetricsResponse(
        long total,
        long success,
        long failed,
        long timeout,
        long retries,
        Double successRate,
        Double timeoutRate,
        Long averageLatencyMs,
        boolean sloBreached
    ) {}

    public record TaskStatusReportRequest(
        String source,
        String sourceStatus,
        String stage,
        String message,
        Instant reportedAt
    ) {}

    public record TaskStatusReportResponse(
        String reportId,
        String previousStatus,
        String mappedStatus,
        boolean updated,
        Instant timestamp
    ) {}

    public record TaskSuspendRequest(
        String reason,
        String note
    ) {}

    public record TaskResumeRequest(
        String note
    ) {}

    public record TaskEmergencyRequest(
        String level,
        String reason,
        String note
    ) {}

    public record TaskTrackPoint(
        Double latitude,
        Double longitude,
        Double altitude,
        Integer batteryLevel,
        Instant recordedAt
    ) {}

    public record TaskTrackResponse(
        Long taskId,
        int totalPoints,
        int returnedPoints,
        Integer stepSeconds,
        Instant startAt,
        Instant endAt,
        List<TaskTrackPoint> points
    ) {}

    public record TaskReplayResponse(
        Long taskId,
        int totalPoints,
        int returnedPoints,
        Integer stepSeconds,
        Instant startAt,
        Instant endAt,
        List<TaskTrackPoint> points
    ) {}

    public record TaskForceStatusRequest(
        String status,
        String reason,
        String note
    ) {}

    public record TaskForceStatusResponse(
        String previousStatus,
        String currentStatus,
        String reason,
        Instant updatedAt
    ) {}

    public record TaskStatusAuditResponse(
        String id,
        String action,
        String beforeStatus,
        String afterStatus,
        String operator,
        String source,
        String reason,
        String message,
        Instant reportedAt,
        Instant createdAt
    ) {
        public static TaskStatusAuditResponse from(com.smartpatrol.task.domain.TaskStatusAudit audit) {
            return new TaskStatusAuditResponse(
                audit.getId() == null ? null : audit.getId().toString(),
                audit.getAction(),
                audit.getBeforeStatus(),
                audit.getAfterStatus(),
                audit.getOperator(),
                audit.getSource(),
                audit.getReason(),
                audit.getMessage(),
                audit.getReportedAt(),
                audit.getCreatedAt()
            );
        }
    }

    public record TaskDispatchRequest(
        String requestId,
        String version,
        Map<String, Object> payload,
        String note
    ) {}

    public record TaskDispatchResponse(
        String dispatchId,
        String requestId,
        String status,
        Map<String, Object> payload,
        Instant dispatchedAt
    ) {}

    public record TaskDispatchRetryRequest(
        String requestId,
        String dispatchId,
        String newRequestId,
        String note
    ) {}

    public record TaskDispatchAckRequest(
        String requestId,
        String status,
        String stage,
        String message,
        Map<String, Object> response,
        Instant reportedAt
    ) {}

    public record TaskDispatchAckResponse(
        String dispatchId,
        String requestId,
        String status,
        String mappedStatus,
        boolean updated,
        Instant acknowledgedAt
    ) {}

    public record TaskDispatchTimeoutResponse(
        int timedOut,
        int cancelled,
        Instant checkedAt
    ) {}

    public record WaylineUploadRequest(
        String requestId,
        String gatewaySn,
        String version,
        Map<String, Object> payload,
        String resourceKey,
        Map<String, Object> metadata,
        Integer minBattery,
        Boolean requireOnline,
        Boolean requireDockOnline,
        String note
    ) {}

    public record WaylineExecuteRequest(
        String requestId,
        String gatewaySn,
        String uploadRequestId,
        String uploadDispatchId,
        String resourceKey,
        Map<String, Object> metadata,
        Integer minBattery,
        Boolean requireOnline,
        Boolean requireDockOnline,
        String note
    ) {}

    public record WaylineCancelRequest(
        String requestId,
        String gatewaySn,
        String note
    ) {}

    public record WaylineCommandResponse(
        String dispatchId,
        String requestId,
        String action,
        String gatewaySn,
        Long mqttCommandId,
        String tid,
        String bid,
        String status,
        Instant dispatchedAt,
        Map<String, Object> payload
    ) {}

    public record WaylineProgressRequest(
        String stage,
        String status,
        String message,
        Integer progress,
        Instant reportedAt
    ) {}

    public record WaylineProgressResponse(
        String previousStatus,
        String mappedStatus,
        boolean updated,
        Integer progress,
        Instant timestamp
    ) {}

    public record TaskDispatchRecordResponse(
        String dispatchId,
        String requestId,
        String action,
        String gatewaySn,
        String status,
        String message,
        Integer retryCount,
        Instant dispatchedAt,
        Instant acknowledgedAt
    ) {
        public static TaskDispatchRecordResponse from(com.smartpatrol.task.domain.TaskDispatchAudit audit) {
            return new TaskDispatchRecordResponse(
                audit.getId() == null ? null : audit.getId().toString(),
                audit.getRequestId(),
                audit.getAction(),
                audit.getGatewaySn(),
                audit.getStatus(),
                audit.getMessage(),
                audit.getRetryCount(),
                audit.getDispatchedAt(),
                audit.getAcknowledgedAt()
            );
        }
    }

    public record StreamSignRequest(
        String type,
        Long expiresInSeconds
    ) {}

    public record StreamSignResponse(
        String type,
        String url,
        Instant expiresAt
    ) {}

    public record StreamInfoResponse(
        String type,
        String status,
        String url,
        Integer latencyMs
    ) {}

    public record AiEventResponse(
        String id,
        String label,
        Double confidence,
        Instant timestamp
    ) {
        public static AiEventResponse from(String label, Double confidence) {
            return new AiEventResponse(
                UUID.randomUUID().toString(),
                label,
                confidence,
                Instant.now()
            );
        }

        public static AiEventResponse from(com.smartpatrol.task.domain.TaskAiEvent event) {
            return new AiEventResponse(
                event.getId() == null ? null : event.getId().toString(),
                event.getLabel(),
                event.getConfidence(),
                event.getDetectedAt() == null ? event.getCreatedAt() : event.getDetectedAt()
            );
        }
    }

    public record CreateAiEventRequest(
        String label,
        Double confidence
    ) {}
}
