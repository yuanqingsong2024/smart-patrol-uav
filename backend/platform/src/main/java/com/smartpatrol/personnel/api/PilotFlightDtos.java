package com.smartpatrol.personnel.api;

import com.smartpatrol.personnel.domain.PilotFlightRecord;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public class PilotFlightDtos {
    public record FlightRecordRequest(
        @NotNull Long taskId,
        @NotNull Long deviceId,
        Long routeId,
        @NotNull Instant startAt,
        @NotNull Instant endAt,
        Integer flightTimeMinutes,
        Double flightDistanceKm,
        String result
    ) {}

    public record FlightRecordResponse(
        Long id,
        Long pilotId,
        Long taskId,
        Long deviceId,
        Long routeId,
        Instant startAt,
        Instant endAt,
        Integer flightTimeMinutes,
        Double flightDistanceKm,
        String result
    ) {
        public static FlightRecordResponse from(PilotFlightRecord record) {
            return new FlightRecordResponse(
                record.getId(),
                record.getPilotId(),
                record.getTaskId(),
                record.getDeviceId(),
                record.getRouteId(),
                record.getStartAt(),
                record.getEndAt(),
                record.getFlightTimeMinutes(),
                record.getFlightDistanceKm(),
                record.getResult() == null ? null : record.getResult().name()
            );
        }
    }

    public record PilotStatsResponse(
        long flightCount,
        long flightTimeTotal,
        double flightDistanceTotal,
        double taskCompletionRate
    ) {}
}
