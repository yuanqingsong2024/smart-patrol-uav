package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.domain.MaintenancePlan;
import com.smartpatrol.fleet.domain.MaintenanceRecord;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public class MaintenanceDtos {
    public record CreatePlanRequest(
        @NotBlank String targetType,
        @NotNull Long targetId,
        @NotBlank String title,
        Instant scheduledAt,
        String description
    ) {}

    public record PlanResponse(
        Long id,
        String targetType,
        Long targetId,
        String title,
        Instant scheduledAt,
        String status,
        String description
    ) {
        public static PlanResponse from(MaintenancePlan plan) {
            return new PlanResponse(
                plan.getId(),
                plan.getTargetType(),
                plan.getTargetId(),
                plan.getTitle(),
                plan.getScheduledAt(),
                plan.getStatus(),
                plan.getDescription()
            );
        }
    }

    public record CreateRecordRequest(
        Long planId,
        @NotBlank String targetType,
        @NotNull Long targetId,
        Instant performedAt,
        String engineer,
        String result,
        String notes
    ) {}

    public record RecordResponse(
        Long id,
        Long planId,
        String targetType,
        Long targetId,
        Instant performedAt,
        String engineer,
        String result,
        String notes
    ) {
        public static RecordResponse from(MaintenanceRecord record) {
            return new RecordResponse(
                record.getId(),
                record.getPlanId(),
                record.getTargetType(),
                record.getTargetId(),
                record.getPerformedAt(),
                record.getEngineer(),
                record.getResult(),
                record.getNotes()
            );
        }
    }
}
