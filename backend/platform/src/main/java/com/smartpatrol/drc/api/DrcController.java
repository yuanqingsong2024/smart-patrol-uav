package com.smartpatrol.drc.api;

import com.smartpatrol.drc.application.DrcService;
import com.smartpatrol.shared.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/drc")
public class DrcController {
    private final DrcService drcService;

    public DrcController(DrcService drcService) {
        this.drcService = drcService;
    }

    @PostMapping("/sessions")
    public ApiResponse<DrcDtos.SessionResponse> createSession(@RequestBody DrcDtos.CreateSessionRequest request) {
        return ApiResponse.ok(drcService.createSession(request));
    }

    @PostMapping("/sessions/{sessionId}/heartbeat")
    public ApiResponse<DrcDtos.SessionResponse> heartbeat(
        @PathVariable String sessionId,
        @RequestBody(required = false) DrcDtos.HeartbeatRequest request
    ) {
        return ApiResponse.ok(drcService.heartbeat(sessionId, request));
    }

    @PostMapping("/sessions/{sessionId}/mode")
    public ApiResponse<DrcDtos.SessionResponse> switchMode(
        @PathVariable String sessionId,
        @RequestBody DrcDtos.ModeSwitchRequest request
    ) {
        return ApiResponse.ok(drcService.switchMode(sessionId, request));
    }

    @PostMapping("/sessions/{sessionId}/release")
    public ApiResponse<DrcDtos.SessionResponse> release(@PathVariable String sessionId) {
        return ApiResponse.ok(drcService.release(sessionId));
    }

    @PostMapping("/sessions/{sessionId}/commands")
    public ApiResponse<DrcDtos.CommandResponse> command(
        @PathVariable String sessionId,
        @RequestBody DrcDtos.CommandRequest request
    ) {
        return ApiResponse.ok(drcService.command(sessionId, request));
    }

    @PostMapping("/sessions/{sessionId}/commands/ack")
    public ApiResponse<DrcDtos.CommandAckResponse> acknowledge(
        @PathVariable String sessionId,
        @RequestBody DrcDtos.CommandAckRequest request
    ) {
        return ApiResponse.ok(drcService.acknowledge(sessionId, request));
    }
}
