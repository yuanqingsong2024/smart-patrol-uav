package com.smartpatrol.telemetry.application;

public record TelemetryFieldMapping(
    String sourceField,
    String targetField,
    String sourceUnit,
    String targetUnit,
    Double scale,
    String description
) {
}
