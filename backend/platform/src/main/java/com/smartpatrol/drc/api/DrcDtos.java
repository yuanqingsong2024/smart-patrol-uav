package com.smartpatrol.drc.api;

import java.time.Instant;
import java.util.Map;

public class DrcDtos {
    public record CreateSessionRequest(
        Long taskId,
        Long deviceId,
        String operatorId,
        String mode,
        Boolean force,
        Long expiresInSeconds
    ) {}

    public record SessionResponse(
        String sessionId,
        Long taskId,
        Long deviceId,
        String operatorId,
        String mode,
        String status,
        Instant expiresAt,
        Instant lastHeartbeatAt
    ) {}

    public record HeartbeatRequest(
        String sessionId,
        Instant timestamp
    ) {}

    public record ModeSwitchRequest(
        String mode
    ) {}

    public record CommandRequest(
        String command,
        Long sequence,
        Map<String, Double> params,
        Integer priority,
        String note
    ) {}

    public record CommandResponse(
        String sessionId,
        Long sequence,
        String status,
        Instant timestamp
    ) {}

    public record CommandAckRequest(
        Long sequence,
        String status,
        String message,
        Instant timestamp
    ) {}

    public record CommandAckResponse(
        String sessionId,
        Long sequence,
        String status,
        Long latencyMs,
        Instant timestamp
    ) {}
}
