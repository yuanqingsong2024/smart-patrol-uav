package com.smartpatrol.telemetry.api;

import com.smartpatrol.telemetry.domain.TelemetryRecord;
import java.time.Instant;

public class TelemetryDtos {
    public record CreateTelemetryRequest(
        Long deviceId,
        Double latitude,
        Double longitude,
        Double altitude,
        Integer batteryLevel,
        Instant recordedAt
    ) {}

    public record TelemetryResponse(
        Long id,
        Long taskId,
        Long deviceId,
        Double latitude,
        Double longitude,
        Double altitude,
        Integer batteryLevel,
        Instant recordedAt
    ) {
        public static TelemetryResponse from(TelemetryRecord record) {
            return new TelemetryResponse(
                record.getId(),
                record.getTaskId(),
                record.getDeviceId(),
                record.getLatitude(),
                record.getLongitude(),
                record.getAltitude(),
                record.getBatteryLevel(),
                record.getRecordedAt()
            );
        }
    }
}
