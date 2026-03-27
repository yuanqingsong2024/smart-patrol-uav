package com.smartpatrol.live.api;

import java.time.Instant;
import java.util.List;

public class LiveDtos {
    public record LiveStartRequest(
        String source,
        String sourceId,
        Long taskId,
        Long deviceId,
        String protocol,
        String quality,
        String streamProfile,
        String resolution,
        Integer bitrateKbps,
        Integer frameRate,
        String lens,
        Long expiresInSeconds
    ) {}

    public record LiveSessionResponse(
        String sessionId,
        String source,
        String sourceId,
        Long taskId,
        Long deviceId,
        String protocol,
        String quality,
        String streamProfile,
        String resolution,
        Integer bitrateKbps,
        Integer frameRate,
        String lens,
        String status,
        String url,
        Instant expiresAt,
        Instant lastHeartbeatAt,
        Integer latencyMs
    ) {}

    public record LiveStopResponse(
        String sessionId,
        String status,
        Instant timestamp
    ) {}

    public record LiveQualityRequest(
        String quality,
        String streamProfile,
        String resolution,
        Integer bitrateKbps,
        Integer frameRate
    ) {}

    public record LiveLensRequest(
        String lens
    ) {}

    public record LiveProtocolRequest(
        String protocol
    ) {}

    public record LiveHeartbeatRequest(
        Integer latencyMs,
        Instant timestamp
    ) {}

    public record LiveReconnectResponse(
        String sessionId,
        String status,
        Instant timestamp
    ) {}

    public record LiveProtocolsResponse(
        List<String> protocols,
        String defaultProtocol
    ) {}

    public record LiveCapabilitiesResponse(
        String source,
        List<String> protocols,
        List<String> qualities,
        List<String> lenses,
        List<String> streamProfiles
    ) {}
}
