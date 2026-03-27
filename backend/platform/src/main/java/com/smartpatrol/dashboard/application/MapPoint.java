package com.smartpatrol.dashboard.application;

import java.time.Instant;

public record MapPoint(
    Long deviceId,
    String deviceName,
    String status,
    Double latitude,
    Double longitude,
    Double altitude,
    Integer batteryLevel,
    Instant recordedAt
) {
}
