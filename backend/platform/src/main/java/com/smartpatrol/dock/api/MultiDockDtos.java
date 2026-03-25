package com.smartpatrol.dock.api;

import java.time.Instant;
import java.util.List;

public class MultiDockDtos {
    public record DockStatusSummary(
        Long dockId,
        String name,
        String status,
        Integer availableSlots,
        Integer activeTasks,
        Instant lastHeartbeatAt
    ) {}

    public record DockAssignmentRequest(
        Long taskId,
        Long dockId,
        String reason,
        Boolean force
    ) {}

    public record DockAssignmentResponse(
        Long taskId,
        Long dockId,
        String status,
        Instant timestamp
    ) {}

    public record DockScheduleRequest(
        Long taskId,
        List<Long> candidateDockIds,
        String policy
    ) {}

    public record DockScheduleResponse(
        Long taskId,
        Long selectedDockId,
        String policy,
        String status,
        Instant timestamp
    ) {}
}
