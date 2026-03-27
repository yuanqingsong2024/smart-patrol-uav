package com.smartpatrol.drc.application;

import com.smartpatrol.drc.api.DrcDtos;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.shared.realtime.TaskWebSocketBroadcaster;
import com.smartpatrol.task.domain.Task;
import com.smartpatrol.task.domain.TaskStatus;
import com.smartpatrol.task.infrastructure.TaskMapper;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.HashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class DrcService {
    private static final Set<String> COMMAND_BLACKLIST = Set.of("factory.reset", "format.disk");

    private final TaskMapper taskMapper;
    private final TaskWebSocketBroadcaster broadcaster;
    private final long heartbeatTimeoutSeconds;
    private final long defaultSessionSeconds;
    private final int maxSequenceGap;

    private final Map<String, DrcSession> sessions = new ConcurrentHashMap<>();
    private final Map<Long, String> activeSessionByTask = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Instant>> lastCommandAt = new ConcurrentHashMap<>();
    private final Map<String, PendingCommand> pendingCommands = new ConcurrentHashMap<>();

    public DrcService(
        TaskMapper taskMapper,
        TaskWebSocketBroadcaster broadcaster,
        @Value("${drc.heartbeat-timeout-seconds:15}") long heartbeatTimeoutSeconds,
        @Value("${drc.session-default-seconds:300}") long defaultSessionSeconds,
        @Value("${drc.sequence-max-gap:1000}") int maxSequenceGap
    ) {
        this.taskMapper = taskMapper;
        this.broadcaster = broadcaster;
        this.heartbeatTimeoutSeconds = Math.max(heartbeatTimeoutSeconds, 5);
        this.defaultSessionSeconds = Math.max(defaultSessionSeconds, 60);
        this.maxSequenceGap = Math.max(maxSequenceGap, 100);
    }

    public DrcDtos.SessionResponse createSession(DrcDtos.CreateSessionRequest request) {
        if (request == null || request.taskId() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "taskId is required", null);
        }
        Task task = taskMapper.selectById(request.taskId());
        if (task == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Task not found", String.valueOf(request.taskId()));
        }
        precheckTask(task);
        cleanupExpired(task.getId());
        String existingSessionId = activeSessionByTask.get(task.getId());
        boolean force = Boolean.TRUE.equals(request.force());
        if (existingSessionId != null && sessions.containsKey(existingSessionId)) {
            DrcSession existing = sessions.get(existingSessionId);
            if (!force && existing != null && (request.operatorId() == null || !request.operatorId().equals(existing.operatorId))) {
                throw new ApiException(ErrorCode.CONFLICT, "Active session exists", existingSessionId);
            }
            if (existing != null) {
                existing.status = "REPLACED";
            }
            sessions.remove(existingSessionId);
        }
        String sessionId = UUID.randomUUID().toString();
        Instant now = Instant.now();
        long expiresIn = request.expiresInSeconds() == null ? defaultSessionSeconds : request.expiresInSeconds();
        Instant expiresAt = now.plusSeconds(Math.max(expiresIn, 60));
        String mode = normalizeMode(request.mode());
        DrcSession session = new DrcSession(
            sessionId,
            task.getId(),
            request.deviceId() == null ? task.getDeviceId() : request.deviceId(),
            request.operatorId(),
            mode,
            "ACTIVE",
            now,
            now,
            expiresAt,
            0L
        );
        sessions.put(sessionId, session);
        activeSessionByTask.put(task.getId(), sessionId);
        broadcaster.broadcast("drc.session", Map.of("sessionId", sessionId, "taskId", task.getId(), "status", "ACTIVE"));
        return toResponse(session);
    }

    public DrcDtos.SessionResponse heartbeat(String sessionId, DrcDtos.HeartbeatRequest request) {
        DrcSession session = getSession(sessionId);
        cleanupExpired(session.taskId);
        session.lastHeartbeatAt = request != null && request.timestamp() != null ? request.timestamp() : Instant.now();
        return toResponse(session);
    }

    public DrcDtos.SessionResponse switchMode(String sessionId, DrcDtos.ModeSwitchRequest request) {
        DrcSession session = getSession(sessionId);
        cleanupExpired(session.taskId);
        session.mode = normalizeMode(request == null ? null : request.mode());
        return toResponse(session);
    }

    public DrcDtos.SessionResponse release(String sessionId) {
        DrcSession session = getSession(sessionId);
        session.status = "RELEASED";
        sessions.remove(sessionId);
        activeSessionByTask.remove(session.taskId, sessionId);
        broadcaster.broadcast("drc.session", Map.of("sessionId", sessionId, "taskId", session.taskId, "status", "RELEASED"));
        return toResponse(session);
    }

    public DrcDtos.CommandResponse command(String sessionId, DrcDtos.CommandRequest request) {
        DrcSession session = getSession(sessionId);
        cleanupExpired(session.taskId);
        ensureSessionActive(session);
        if (request == null || request.command() == null || request.command().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "command is required", null);
        }
        if (COMMAND_BLACKLIST.contains(request.command())) {
            throw new ApiException(ErrorCode.FORBIDDEN, "Command is blocked", request.command());
        }
        DrcCommandPolicy policy = DrcCommandPolicy.of(request.command());
        if (policy == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Unsupported command", request.command());
        }
        enforceRateLimit(sessionId, policy);
        enforceParamBounds(request, policy);
        enforceSequence(request.sequence(), session.sequence);
        session.sequence = request.sequence() == null ? session.sequence : request.sequence();

        String pendingKey = pendingKey(sessionId, request.sequence());
        pendingCommands.put(pendingKey, new PendingCommand(sessionId, request.sequence(), Instant.now(), policy.command, request.note()));
        Map<String, Object> event = new HashMap<>();
        event.put("sessionId", sessionId);
        event.put("taskId", session.taskId);
        event.put("deviceId", session.deviceId);
        event.put("command", request.command());
        event.put("sequence", request.sequence());
        event.put("priority", policy.priority);
        event.put("note", request.note());
        broadcaster.broadcast("drc.command", event);
        return new DrcDtos.CommandResponse(sessionId, request.sequence(), "ACCEPTED", Instant.now());
    }

    public DrcDtos.CommandAckResponse acknowledge(String sessionId, DrcDtos.CommandAckRequest request) {
        DrcSession session = getSession(sessionId);
        cleanupExpired(session.taskId);
        ensureSessionActive(session);
        if (request == null || request.sequence() == null) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "sequence is required", null);
        }
        PendingCommand pending = pendingCommands.remove(pendingKey(sessionId, request.sequence()));
        if (pending == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Pending command not found", request.sequence().toString());
        }
        Instant ackTime = request.timestamp() == null ? Instant.now() : request.timestamp();
        long latencyMs = Math.max(0, Duration.between(pending.acceptedAt, ackTime).toMillis());
        Map<String, Object> event = new HashMap<>();
        event.put("sessionId", sessionId);
        event.put("taskId", session.taskId);
        event.put("deviceId", session.deviceId);
        event.put("command", pending.command);
        event.put("sequence", request.sequence());
        event.put("status", request.status());
        event.put("message", request.message());
        event.put("timestamp", ackTime.toString());
        broadcaster.broadcast("drc.ack", event);
        return new DrcDtos.CommandAckResponse(sessionId, request.sequence(), normalizeStatus(request.status()), latencyMs, ackTime);
    }

    private void precheckTask(Task task) {
        if (task.getStatus() != TaskStatus.RUNNING) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Task must be running", task.getStatus().name());
        }
    }

    private void ensureSessionActive(DrcSession session) {
        if (!"ACTIVE".equals(session.status)) {
            throw new ApiException(ErrorCode.INVALID_STATE, "Session not active", session.status);
        }
    }

    private void enforceRateLimit(String sessionId, DrcCommandPolicy policy) {
        Map<String, Instant> lastByCommand = lastCommandAt.computeIfAbsent(sessionId, key -> new ConcurrentHashMap<>());
        Instant now = Instant.now();
        Instant last = lastByCommand.get(policy.command);
        if (last != null && Duration.between(last, now).getSeconds() < policy.minIntervalSeconds) {
            throw new ApiException(ErrorCode.RATE_LIMITED, "Command rate limited", policy.command);
        }
        lastByCommand.put(policy.command, now);
    }

    private void enforceParamBounds(DrcDtos.CommandRequest request, DrcCommandPolicy policy) {
        if (request.params() == null || request.params().isEmpty()) {
            return;
        }
        for (Map.Entry<String, Double> entry : request.params().entrySet()) {
            Double value = entry.getValue();
            if (value == null) {
                continue;
            }
            if (value < policy.minValue || value > policy.maxValue) {
                throw new ApiException(ErrorCode.INVALID_PARAM, "Param out of range", entry.getKey());
            }
        }
    }

    private void enforceSequence(Long sequence, long lastSequence) {
        if (sequence == null) {
            return;
        }
        if (sequence <= lastSequence) {
            throw new ApiException(ErrorCode.CONFLICT, "Sequence out of order", sequence.toString());
        }
        if (sequence - lastSequence > maxSequenceGap) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "Sequence gap too large", sequence.toString());
        }
    }

    private void cleanupExpired(Long taskId) {
        Instant now = Instant.now();
        String sessionId = activeSessionByTask.get(taskId);
        if (sessionId == null) {
            return;
        }
        DrcSession session = sessions.get(sessionId);
        if (session == null) {
            return;
        }
        boolean expired = session.expiresAt.isBefore(now)
            || session.lastHeartbeatAt.plusSeconds(heartbeatTimeoutSeconds).isBefore(now);
        if (expired) {
            session.status = "EXPIRED";
            sessions.remove(sessionId);
            activeSessionByTask.remove(taskId, sessionId);
            broadcaster.broadcast("drc.session", Map.of("sessionId", sessionId, "taskId", taskId, "status", "EXPIRED"));
        }
    }

    private DrcSession getSession(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "sessionId is required", null);
        }
        DrcSession session = sessions.get(sessionId);
        if (session == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Session not found", sessionId);
        }
        return session;
    }

    private String normalizeMode(String mode) {
        if (mode == null || mode.isBlank()) {
            return "DRC";
        }
        String value = mode.trim().toUpperCase();
        return switch (value) {
            case "REMOTE", "DRC" -> value;
            default -> "DRC";
        };
    }

    private String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return "EXECUTED";
        }
        String value = status.trim().toUpperCase();
        return switch (value) {
            case "ACCEPTED", "REJECTED", "EXECUTED", "FAILED" -> value;
            default -> "EXECUTED";
        };
    }

    private String pendingKey(String sessionId, Long sequence) {
        return sessionId + ":" + (sequence == null ? "0" : sequence);
    }

    private DrcDtos.SessionResponse toResponse(DrcSession session) {
        return new DrcDtos.SessionResponse(
            session.id,
            session.taskId,
            session.deviceId,
            session.operatorId,
            session.mode,
            session.status,
            session.expiresAt,
            session.lastHeartbeatAt
        );
    }

    private static class DrcSession {
        private final String id;
        private final Long taskId;
        private final Long deviceId;
        private final String operatorId;
        private String mode;
        private String status;
        private final Instant createdAt;
        private Instant lastHeartbeatAt;
        private final Instant expiresAt;
        private long sequence;

        private DrcSession(
            String id,
            Long taskId,
            Long deviceId,
            String operatorId,
            String mode,
            String status,
            Instant createdAt,
            Instant lastHeartbeatAt,
            Instant expiresAt,
            long sequence
        ) {
            this.id = id;
            this.taskId = taskId;
            this.deviceId = deviceId;
            this.operatorId = operatorId;
            this.mode = mode;
            this.status = status;
            this.createdAt = createdAt;
            this.lastHeartbeatAt = lastHeartbeatAt;
            this.expiresAt = expiresAt;
            this.sequence = sequence;
        }
    }

    private static class PendingCommand {
        private final String sessionId;
        private final Long sequence;
        private final Instant acceptedAt;
        private final String command;
        private final String note;

        private PendingCommand(String sessionId, Long sequence, Instant acceptedAt, String command, String note) {
            this.sessionId = sessionId;
            this.sequence = sequence;
            this.acceptedAt = acceptedAt;
            this.command = command;
            this.note = note;
        }
    }

    private record DrcCommandPolicy(
        String command,
        int minIntervalSeconds,
        int priority,
        double minValue,
        double maxValue
    ) {
        private static final Map<String, DrcCommandPolicy> POLICIES = build();

        private static Map<String, DrcCommandPolicy> build() {
            Map<String, DrcCommandPolicy> policies = new HashMap<>();
            policies.put("drc.move", new DrcCommandPolicy("drc.move", 1, 1, -1.0, 1.0));
            policies.put("drc.yaw", new DrcCommandPolicy("drc.yaw", 1, 1, -1.0, 1.0));
            policies.put("drc.throttle", new DrcCommandPolicy("drc.throttle", 1, 1, -1.0, 1.0));
            policies.put("gimbal.pitch", new DrcCommandPolicy("gimbal.pitch", 1, 1, -90.0, 30.0));
            policies.put("payload.trigger", new DrcCommandPolicy("payload.trigger", 2, 1, 0.0, 1.0));
            policies.put("emergency.stop", new DrcCommandPolicy("emergency.stop", 0, 10, 0.0, 1.0));
            policies.put("emergency.land", new DrcCommandPolicy("emergency.land", 0, 10, 0.0, 1.0));
            return policies;
        }

        public static DrcCommandPolicy of(String command) {
            if (command == null) {
                return null;
            }
            return POLICIES.get(command);
        }
    }
}
