package com.smartpatrol.personnel.api;

import com.smartpatrol.personnel.domain.Pilot;
import com.smartpatrol.personnel.domain.PilotAssignment;
import com.smartpatrol.personnel.domain.PilotLicenseStatus;
import com.smartpatrol.personnel.domain.PilotStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public class PilotDtos {
    public record PilotResponse(
        Long id,
        String name,
        PilotStatus status,
        String licenseNo,
        String licenseType,
        PilotLicenseStatus licenseStatus,
        Instant validFrom,
        Instant validTo
    ) {
        public static PilotResponse from(Pilot pilot) {
            return new PilotResponse(
                pilot.getId(),
                pilot.getName(),
                pilot.getStatus(),
                pilot.getLicenseNo(),
                pilot.getLicenseType(),
                pilot.getLicenseStatus(),
                pilot.getValidFrom(),
                pilot.getValidTo()
            );
        }
    }

    public record CreatePilotRequest(
        @NotBlank String name,
        String status,
        String licenseNo,
        String licenseType,
        String licenseStatus,
        Instant validFrom,
        Instant validTo
    ) {}

    public record UpdatePilotRequest(
        String name,
        String status,
        String licenseNo,
        String licenseType,
        String licenseStatus,
        Instant validFrom,
        Instant validTo
    ) {}

    public record AssignmentRequest(
        @NotNull Long taskId,
        @NotNull Long deviceId,
        @NotNull Instant startAt,
        @NotNull Instant endAt
    ) {}

    public record AssignmentResponse(
        Long id,
        Long pilotId,
        Long taskId,
        Long deviceId,
        Instant startAt,
        Instant endAt,
        String status
    ) {
        public static AssignmentResponse from(PilotAssignment assignment) {
            return new AssignmentResponse(
                assignment.getId(),
                assignment.getPilotId(),
                assignment.getTaskId(),
                assignment.getDeviceId(),
                assignment.getStartAt(),
                assignment.getEndAt(),
                assignment.getStatus() == null ? null : assignment.getStatus().name()
            );
        }
    }

}
