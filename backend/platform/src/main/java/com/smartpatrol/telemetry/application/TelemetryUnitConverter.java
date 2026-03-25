package com.smartpatrol.telemetry.application;

import java.time.Instant;

public final class TelemetryUnitConverter {
    private TelemetryUnitConverter() {
    }

    public static Double applyScale(Double value, Double scale) {
        if (value == null) {
            return null;
        }
        if (scale == null) {
            return value;
        }
        return value * scale;
    }

    public static Double metersToFeet(Double meters) {
        return applyScale(meters, 3.28084);
    }

    public static Double feetToMeters(Double feet) {
        return applyScale(feet, 0.3048);
    }

    public static Double kmhToMps(Double kmh) {
        return applyScale(kmh, 0.277778);
    }

    public static Double mpsToKmh(Double mps) {
        return applyScale(mps, 3.6);
    }

    public static Double ratioToPercent(Double ratio) {
        return applyScale(ratio, 100.0);
    }

    public static Instant toInstantFromMillis(Long timestampMs) {
        if (timestampMs == null) {
            return null;
        }
        return Instant.ofEpochMilli(timestampMs);
    }
}
