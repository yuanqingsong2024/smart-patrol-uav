package com.smartpatrol.live.api;

import com.smartpatrol.live.application.LiveService;
import com.smartpatrol.shared.api.ApiResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/live")
public class LiveController {
    private final LiveService liveService;

    public LiveController(LiveService liveService) {
        this.liveService = liveService;
    }

    @PostMapping("/sessions")
    public ApiResponse<LiveDtos.LiveSessionResponse> start(@RequestBody LiveDtos.LiveStartRequest request) {
        return ApiResponse.ok(liveService.start(request));
    }

    @GetMapping("/sessions")
    public ApiResponse<List<LiveDtos.LiveSessionResponse>> list(
        @RequestParam(required = false) String source,
        @RequestParam(required = false) Long taskId,
        @RequestParam(required = false) Long deviceId
    ) {
        return ApiResponse.ok(liveService.list(source, taskId, deviceId));
    }

    @GetMapping("/sessions/{sessionId}")
    public ApiResponse<LiveDtos.LiveSessionResponse> get(@PathVariable String sessionId) {
        return ApiResponse.ok(liveService.get(sessionId));
    }

    @PostMapping("/sessions/{sessionId}/stop")
    public ApiResponse<LiveDtos.LiveStopResponse> stop(@PathVariable String sessionId) {
        return ApiResponse.ok(liveService.stop(sessionId));
    }

    @PostMapping("/sessions/{sessionId}/quality")
    public ApiResponse<LiveDtos.LiveSessionResponse> updateQuality(
        @PathVariable String sessionId,
        @RequestBody LiveDtos.LiveQualityRequest request
    ) {
        return ApiResponse.ok(liveService.updateQuality(sessionId, request));
    }

    @PostMapping("/sessions/{sessionId}/lens")
    public ApiResponse<LiveDtos.LiveSessionResponse> updateLens(
        @PathVariable String sessionId,
        @RequestBody LiveDtos.LiveLensRequest request
    ) {
        return ApiResponse.ok(liveService.updateLens(sessionId, request));
    }

    @PostMapping("/sessions/{sessionId}/protocol")
    public ApiResponse<LiveDtos.LiveSessionResponse> updateProtocol(
        @PathVariable String sessionId,
        @RequestBody LiveDtos.LiveProtocolRequest request
    ) {
        return ApiResponse.ok(liveService.updateProtocol(sessionId, request));
    }

    @PostMapping("/sessions/{sessionId}/heartbeat")
    public ApiResponse<LiveDtos.LiveSessionResponse> heartbeat(
        @PathVariable String sessionId,
        @RequestBody(required = false) LiveDtos.LiveHeartbeatRequest request
    ) {
        return ApiResponse.ok(liveService.heartbeat(sessionId, request));
    }

    @PostMapping("/sessions/{sessionId}/reconnect")
    public ApiResponse<LiveDtos.LiveReconnectResponse> reconnect(@PathVariable String sessionId) {
        return ApiResponse.ok(liveService.reconnect(sessionId));
    }

    @GetMapping("/protocols")
    public ApiResponse<LiveDtos.LiveProtocolsResponse> protocols() {
        return ApiResponse.ok(liveService.protocols());
    }

    @GetMapping("/capabilities")
    public ApiResponse<LiveDtos.LiveCapabilitiesResponse> capabilities(@RequestParam(required = false) String source) {
        return ApiResponse.ok(liveService.capabilities(source));
    }
}
