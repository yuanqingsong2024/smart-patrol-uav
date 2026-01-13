package com.smartpatrol.telemetry.application;

import org.springframework.stereotype.Service;

@Service
public class TelemetryService {
    public TelemetrySummary getSummary() {
        return new TelemetrySummary(0, 0);
    }
}
