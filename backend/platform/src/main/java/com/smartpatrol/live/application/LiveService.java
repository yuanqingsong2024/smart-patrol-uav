package com.smartpatrol.live.application;

import com.smartpatrol.live.api.LiveDtos;
import com.smartpatrol.shared.error.ApiException;
import com.smartpatrol.shared.error.ErrorCode;
import com.smartpatrol.shared.realtime.TaskWebSocketBroadcaster;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class LiveService {
    private static final List<String> DEFAULT_PROTOCOLS = List.of("webrtc", "hls", "rtmp");
    private static final List<String> DEFAULT_QUALITIES = List.of("LD", "SD", "HD");
    private static final List<String> DEFAULT_STREAM_PROFILES = List.of("main", "sub");
    private static final List<String> DEFAULT_LENSES = List.of("wide", "zoom", "thermal");

    private final TaskWebSocketBroadcaster broadcaster;
    private final String baseUrl;
    private final String signingSecret;
    private final long signingExpireSeconds;
    private final List<String> protocols;
    private final String defaultProtocol;
    private final int latencyAlertThresholdMs;

    private final Map<String, LiveSession> sessions = new ConcurrentHashMap<>();

    public LiveService(
        TaskWebSocketBroadcaster broadcaster,
        @Value("${live.base-url:}") String baseUrl,
        @Value("${live.signing-secret:}") String signingSecret,
        @Value("${live.signing-expire-seconds:600}") long signingExpireSeconds,
        @Value("${live.protocols:}") String protocols,
        @Value("${live.default-protocol:webrtc}") String defaultProtocol,
        @Value("${live.alert-latency-ms:800}") int latencyAlertThresholdMs
    ) {
        this.broadcaster = broadcaster;
        this.baseUrl = baseUrl;
        this.signingSecret = signingSecret;
        this.signingExpireSeconds = signingExpireSeconds <= 0 ? 600 : signingExpireSeconds;
        this.protocols = parseProtocols(protocols);
        this.defaultProtocol = defaultProtocol == null ? "webrtc" : defaultProtocol;
        this.latencyAlertThresholdMs = Math.max(latencyAlertThresholdMs, 200);
    }

    public LiveDtos.LiveSessionResponse start(LiveDtos.LiveStartRequest request) {
        if (request == null || request.source() == null || request.source().isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "source is required", null);
        }
        String protocol = selectProtocol(request.protocol());
        String sessionId = generateSessionId();
        Instant now = Instant.now();
        long expiresIn = request.expiresInSeconds() == null ? signingExpireSeconds : request.expiresInSeconds();
        Instant expiresAt = now.plusSeconds(Math.max(expiresIn, 60));
        LiveSession session =    new LiveSession(
            sessionId,
            request.source().toLowerCase(),
            request.sourceId(),
            request.taskId(),
            request.deviceId(),
            protocol,
            normalizeQuality(request.quality()),
            normalizeStreamProfile(request.streamProfile()),
            request.resolution(),
            request.bitrateKbps(),
            request.frameRate(),
            normalizeLens(request.lens()),
            "ACTIVE",
            now,
            expiresAt,
            now,
            null,
            null
        );
        sessions.put(sessionId, session);
        String url = buildSignedUrl(session, expiresAt);
        broadcaster.broadcast("live.session", Map.of("sessionId", sessionId, "status", "ACTIVE"));
        return toResponse(session, url);
    }

    public List<LiveDtos.LiveSessionResponse> list(String source, Long taskId, Long deviceId) {
        return sessions.values().stream()
            .filter(session -> source == null || source.isBlank() || session.source.equalsIgnoreCase(source))
            .filter(session -> taskId == null || taskId.equals(session.taskId))
            .filter(session -> deviceId == null || deviceId.equals(session.deviceId))
            .map(session -> toResponse(session, buildSignedUrl(session, session.expiresAt)))
            .collect(Collectors.toList());
    }

    public LiveDtos.LiveSessionResponse get(String sessionId) {
        LiveSession session = getSession(sessionId);
        return toResponse(session, buildSignedUrl(session, session.expiresAt));
    }

    public LiveDtos.LiveStopResponse stop(String sessionId) {
        LiveSession session = getSession(sessionId);
        session.status = "STOPPED";
        broadcaster.broadcast("live.session", Map.of("sessionId", sessionId, "status", "STOPPED"));
        return new LiveDtos.LiveStopResponse(sessionId, session.status, Instant.now());
    }

    public LiveDtos.LiveSessionResponse updateQuality(String sessionId, LiveDtos.LiveQualityRequest request) {
        LiveSession session = getSession(sessionId);
        session.quality = normalizeQuality(request == null ? null : request.quality());
        session.streamProfile = normalizeStreamProfile(request == null ? null : request.streamProfile());
        if (request != null) {
            session.resolution = request.resolution();
            session.bitrateKbps = request.bitrateKbps();
            session.frameRate = request.frameRate();
        }
        session.updatedAt = Instant.now();
        broadcaster.broadcast("live.quality", Map.of("sessionId", sessionId, "quality", session.quality));
        return toResponse(session, buildSignedUrl(session, session.expiresAt));
    }

    public LiveDtos.LiveSessionResponse updateLens(String sessionId, LiveDtos.LiveLensRequest request) {
        LiveSession session = getSession(sessionId);
        session.lens = normalizeLens(request == null ? null : request.lens());
        session.updatedAt = Instant.now();
        broadcaster.broadcast("live.lens", Map.of("sessionId", sessionId, "lens", session.lens));
        return toResponse(session, buildSignedUrl(session, session.expiresAt));
    }

    public LiveDtos.LiveSessionResponse updateProtocol(String sessionId, LiveDtos.LiveProtocolRequest request) {
        LiveSession session = getSession(sessionId);
        session.protocol = selectProtocol(request == null ? null : request.protocol());
        session.updatedAt = Instant.now();
        broadcaster.broadcast("live.protocol", Map.of("sessionId", sessionId, "protocol", session.protocol));
        return toResponse(session, buildSignedUrl(session, session.expiresAt));
    }

    public LiveDtos.LiveSessionResponse heartbeat(String sessionId, LiveDtos.LiveHeartbeatRequest request) {
        LiveSession session = getSession(sessionId);
        session.lastHeartbeatAt = request == null || request.timestamp() == null ? Instant.now() : request.timestamp();
        if (request != null) {
            session.latencyMs = request.latencyMs();
            if (session.latencyMs != null && session.latencyMs >= latencyAlertThresholdMs) {
                broadcaster.broadcast("alert.stream", Map.of(
                    "id", "live-" + sessionId,
                    "level", "warning",
                    "message", "High live stream latency",
                    "timestamp", Instant.now().toString(),
                    "taskId", session.taskId,
                    "deviceId", session.deviceId
                ));
            }
        }
        return toResponse(session, buildSignedUrl(session, session.expiresAt));
    }

    public LiveDtos.LiveReconnectResponse reconnect(String sessionId) {
        LiveSession session = getSession(sessionId);
        session.status = "RECONNECTING";
        session.updatedAt = Instant.now();
        broadcaster.broadcast("live.session", Map.of("sessionId", sessionId, "status", "RECONNECTING"));
        session.status = "ACTIVE";
        broadcaster.broadcast("live.session", Map.of("sessionId", sessionId, "status", "ACTIVE"));
        return new LiveDtos.LiveReconnectResponse(sessionId, session.status, Instant.now());
    }

    public LiveDtos.LiveProtocolsResponse protocols() {
        return new LiveDtos.LiveProtocolsResponse(protocols, defaultProtocol);
    }

    public LiveDtos.LiveCapabilitiesResponse capabilities(String source) {
        String normalized = source == null ? "unknown" : source.toLowerCase();
        return new LiveDtos.LiveCapabilitiesResponse(
            normalized,
            protocols,
            DEFAULT_QUALITIES,
            DEFAULT_LENSES,
            DEFAULT_STREAM_PROFILES
        );
    }

    private LiveSession getSession(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new ApiException(ErrorCode.INVALID_PARAM, "sessionId is required", null);
        }
        LiveSession session = sessions.get(sessionId);
        if (session == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "Session not found", sessionId);
        }
        return session;
    }

    private String selectProtocol(String requested) {
        if (requested == null || requested.isBlank()) {
            return protocols.contains(defaultProtocol) ? defaultProtocol : protocols.get(0);
        }
        String value = requested.toLowerCase();
        if (protocols.contains(value)) {
            return value;
        }
        return protocols.contains(defaultProtocol) ? defaultProtocol : protocols.get(0);
    }

    private List<String> parseProtocols(String value) {
        if (value == null || value.isBlank()) {
            return DEFAULT_PROTOCOLS;
        }
        List<String> list = Arrays.stream(value.split(","))
            .map(String::trim)
            .filter(item -> !item.isBlank())
            .map(String::toLowerCase)
            .collect(Collectors.toList());
        return list.isEmpty() ? DEFAULT_PROTOCOLS : list;
    }

    private String normalizeQuality(String quality) {
        if (quality == null || quality.isBlank()) {
            return "HD";
        }
        String value = quality.trim().toUpperCase();
        return DEFAULT_QUALITIES.contains(value) ? value : "HD";
    }

    private String normalizeStreamProfile(String profile) {
        if (profile == null || profile.isBlank()) {
            return "main";
        }
        String value = profile.trim().toLowerCase();
        return DEFAULT_STREAM_PROFILES.contains(value) ? value : "main";
    }

    private String normalizeLens(String lens) {
        if (lens == null || lens.isBlank()) {
            return "wide";
        }
        String value = lens.trim().toLowerCase();
        return DEFAULT_LENSES.contains(value) ? value : "wide";
    }

    private String generateSessionId() {
        return "live-" + Instant.now().toEpochMilli() + "-" + Math.abs((int) (Math.random() * 10000));
    }

    private String buildSignedUrl(LiveSession session, Instant expiresAt) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return null;
        }
        long expires = expiresAt == null ? Instant.now().plusSeconds(signingExpireSeconds).getEpochSecond() : expiresAt.getEpochSecond();
        String payload = session.sessionId + ":" + session.protocol + ":" + expires;
        String token = sign(payload);
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        if (token == null) {
            return base + "/live/" + session.protocol + "/" + session.sessionId + "?expires=" + expires;
        }
        return base + "/live/" + session.protocol + "/" + session.sessionId + "?expires=" + expires + "&token=" + token;
    }

    private String sign(String payload) {
        if (signingSecret == null || signingSecret.isBlank()) {
            return null;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(signingSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (Exception ex) {
            return null;
        }
    }

    private static class LiveSession {
        private final String sessionId;
        private final String source;
        private final String sourceId;
        private final Long taskId;
        private final Long deviceId;
        private String protocol;
        private String quality;
        private String streamProfile;
        private String resolution;
        private Integer bitrateKbps;
        private Integer frameRate;
        private String lens;
        private String status;
        private final Instant createdAt;
        private Instant expiresAt;
        private Instant updatedAt;
        private Instant lastHeartbeatAt;
        private Integer latencyMs;

        private LiveSession(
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
            Instant createdAt,
            Instant expiresAt,
            Instant updatedAt,
            Instant lastHeartbeatAt,
            Integer latencyMs
        ) {
            this.sessionId = sessionId;
            this.source = source;
            this.sourceId = sourceId;
            this.taskId = taskId;
            this.deviceId = deviceId;
            this.protocol = protocol;
            this.quality = quality;
            this.streamProfile = streamProfile;
            this.resolution = resolution;
            this.bitrateKbps = bitrateKbps;
            this.frameRate = frameRate;
            this.lens = lens;
            this.status = status;
            this.createdAt = createdAt;
            this.expiresAt = expiresAt;
            this.updatedAt = updatedAt;
            this.lastHeartbeatAt = lastHeartbeatAt;
            this.latencyMs = latencyMs;
        }
    }

    private LiveDtos.LiveSessionResponse toResponse(LiveSession session, String url) {
        return new LiveDtos.LiveSessionResponse(
            session.sessionId,
            session.source,
            session.sourceId,
            session.taskId,
            session.deviceId,
            session.protocol,
            session.quality,
            session.streamProfile,
            session.resolution,
            session.bitrateKbps,
            session.frameRate,
            session.lens,
            session.status,
            url,
            session.expiresAt,
            session.lastHeartbeatAt,
            session.latencyMs
        );
    }
}
