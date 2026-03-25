package com.smartpatrol.telemetry.application;

import java.util.List;

public final class TelemetryFieldDictionary {
    private static final List<TelemetryFieldMapping> MAPPINGS = List.of(
        new TelemetryFieldMapping("dji.lat", "latitude", "deg", "deg", 1.0, "Latitude"),
        new TelemetryFieldMapping("dji.lng", "longitude", "deg", "deg", 1.0, "Longitude"),
        new TelemetryFieldMapping("dji.altitude_m", "altitude", "m", "m", 1.0, "Altitude in meters"),
        new TelemetryFieldMapping("dji.altitude_ft", "altitude", "ft", "m", 0.3048, "Altitude in feet"),
        new TelemetryFieldMapping("dji.speed_mps", "speed", "m/s", "m/s", 1.0, "Speed in meters per second"),
        new TelemetryFieldMapping("dji.speed_kmh", "speed", "km/h", "m/s", 0.277778, "Speed in kilometers per hour"),
        new TelemetryFieldMapping("dji.heading_deg", "heading", "deg", "deg", 1.0, "Heading in degrees"),
        new TelemetryFieldMapping("dji.battery_percent", "batteryLevel", "%", "%", 1.0, "Battery percent"),
        new TelemetryFieldMapping("dji.battery_ratio", "batteryLevel", "ratio", "%", 100.0, "Battery ratio (0-1)"),
        new TelemetryFieldMapping("dji.signal_percent", "signal", "%", "%", 1.0, "Signal strength"),
        new TelemetryFieldMapping("dji.timestamp_ms", "recordedAt", "ms", "instant", 0.001, "Timestamp in ms")
    );

    private TelemetryFieldDictionary() {
    }

    public static List<TelemetryFieldMapping> list() {
        return MAPPINGS;
    }
}
