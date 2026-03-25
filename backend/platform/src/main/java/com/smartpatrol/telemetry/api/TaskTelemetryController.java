package com.smartpatrol.telemetry.api;

import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.telemetry.application.TelemetryService;
import com.smartpatrol.telemetry.domain.TelemetryRecord;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tasks/{taskId}/telemetry")
public class TaskTelemetryController {
    private final TelemetryService telemetryService;

    public TaskTelemetryController(TelemetryService telemetryService) {
        this.telemetryService = telemetryService;
    }

    @GetMapping("/latest")
    public ApiResponse<TelemetryDtos.TelemetryResponse> latest(@PathVariable Long taskId) {
        Optional<TelemetryRecord> record = telemetryService.getLatest(taskId);
        return ApiResponse.ok(record.map(TelemetryDtos.TelemetryResponse::from).orElse(null));
    }

    @GetMapping("/track")
    public ApiResponse<List<TelemetryDtos.TelemetryResponse>> track(
        @PathVariable Long taskId,
        @RequestParam(required = false) Integer limit
    ) {
        List<TelemetryDtos.TelemetryResponse> records = telemetryService.getTrack(taskId, limit).stream()
            .map(TelemetryDtos.TelemetryResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(records);
    }

    @PostMapping
    public ApiResponse<TelemetryDtos.TelemetryResponse> record(
        @PathVariable Long taskId,
        @Valid @RequestBody TelemetryDtos.CreateTelemetryRequest request
    ) {
        TelemetryRecord record = telemetryService.record(taskId, request);
        return ApiResponse.ok(TelemetryDtos.TelemetryResponse.from(record));
    }
}
