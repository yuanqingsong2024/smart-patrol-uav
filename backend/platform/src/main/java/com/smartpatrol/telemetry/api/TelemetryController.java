package com.smartpatrol.telemetry.api;

import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.telemetry.application.TelemetryFieldDictionary;
import com.smartpatrol.telemetry.application.TelemetryFieldMapping;
import com.smartpatrol.telemetry.application.TelemetryService;
import com.smartpatrol.telemetry.application.TelemetrySummary;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/telemetry")
public class TelemetryController {
    private final TelemetryService telemetryService;

    public TelemetryController(TelemetryService telemetryService) {
        this.telemetryService = telemetryService;
    }

    @GetMapping("/summary")
    public ApiResponse<TelemetrySummary> summary() {
        return ApiResponse.ok(telemetryService.getSummary());
    }

    @GetMapping("/fields")
    public ApiResponse<List<TelemetryFieldMapping>> fields() {
        return ApiResponse.ok(TelemetryFieldDictionary.list());
    }
}
