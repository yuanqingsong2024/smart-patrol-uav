package com.smartpatrol.dashboard.application;

import java.time.Instant;

public record DeviceSummaryCard(
    Long deviceId,
    String title,
    String name,
    String serialNumber,
    String status,
    String healthStatus,
    Integer batteryLevel,
    Double latitude,
    Double longitude,
    Instant recordedAt,
    Instant lastSeenAt
) {
}
