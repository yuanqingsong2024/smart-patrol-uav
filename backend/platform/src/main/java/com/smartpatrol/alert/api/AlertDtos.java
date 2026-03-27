package com.smartpatrol.alert.api;

import java.time.Instant;
import java.util.List;

public class AlertDtos {
    public record AlertAggregateResponse(
        Instant from,
        Instant to,
        String bucket,
        List<AlertTargetAggregate> byTarget,
        List<AlertTimeAggregate> byTime,
        List<AlertSourceAggregate> bySource
    ) {}

    public record AlertTargetAggregate(
        String targetType,
        Long targetId,
        long total,
        long open,
        Instant latestAt
    ) {}

    public record AlertTimeAggregate(
        String bucketStart,
        long total,
        long open
    ) {}

    public record AlertSourceAggregate(
        String source,
        long total,
        long open
    ) {}
}
