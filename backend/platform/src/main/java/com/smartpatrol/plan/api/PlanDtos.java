package com.smartpatrol.plan.api;

import com.smartpatrol.plan.domain.Plan;
import com.smartpatrol.plan.domain.PlanStatus;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public class PlanDtos {
    public record CreatePlanRequest(
        @NotBlank String name,
        Long deviceId,
        Long routeId,
        Instant scheduledAt,
        String description,
        Map<String, Object> scheduleRule
    ) {}

    public record UpdatePlanRequest(
        String name,
        Long deviceId,
        Long routeId,
        Instant scheduledAt,
        String description,
        Map<String, Object> scheduleRule
    ) {}

    public record ReviewPlanRequest(
        String reason
    ) {}

    public record PlanResponse(
        Long id,
        String name,
        PlanStatus status,
        Long deviceId,
        Long routeId,
        Instant scheduledAt,
        String description,
        Map<String, Object> scheduleRule,
        Instant createdAt,
        Instant updatedAt
    ) {
        public static PlanResponse from(Plan plan) {
            return new PlanResponse(
                plan.getId(),
                plan.getName(),
                plan.getStatus(),
                plan.getDeviceId(),
                plan.getRouteId(),
                plan.getScheduledAt(),
                plan.getDescription(),
                null,
                plan.getCreatedAt(),
                plan.getUpdatedAt()
            );
        }

        public static PlanResponse from(Plan plan, Map<String, Object> scheduleRule) {
            return new PlanResponse(
                plan.getId(),
                plan.getName(),
                plan.getStatus(),
                plan.getDeviceId(),
                plan.getRouteId(),
                plan.getScheduledAt(),
                plan.getDescription(),
                scheduleRule,
                plan.getCreatedAt(),
                plan.getUpdatedAt()
            );
        }
    }

    public record PlanApprovalResponse(
        Long id,
        Long planId,
        String action,
        PlanStatus fromStatus,
        PlanStatus toStatus,
        String reviewer,
        String reason,
        Instant reviewedAt,
        Instant createdAt
    ) {
        public static PlanApprovalResponse from(com.smartpatrol.plan.domain.PlanApproval approval) {
            return new PlanApprovalResponse(
                approval.getId(),
                approval.getPlanId(),
                approval.getAction(),
                approval.getFromStatus(),
                approval.getToStatus(),
                approval.getReviewer(),
                approval.getReason(),
                approval.getReviewedAt(),
                approval.getCreatedAt()
            );
        }
    }

    public record SchedulePreviewResponse(
        Long planId,
        String timezone,
        List<ScheduleItem> items
    ) {}

    public record ScheduleItem(
        String scheduleId,
        Instant runAt,
        Instant windowStart,
        Instant windowEnd,
        String status,
        List<ScheduleConflict> conflicts
    ) {}

    public record ScheduleConflict(
        String type,
        Long targetId,
        Long planId,
        String reason
    ) {}

    public record GenerateResultResponse(
        Long planId,
        int generated,
        int skipped,
        int conflicts,
        int failed,
        int total
    ) {}

    public record DjiTaskModelResponse(
        Long planId,
        Long routeId,
        String version,
        String upgradedFrom,
        Map<String, Object> model
    ) {}
}
