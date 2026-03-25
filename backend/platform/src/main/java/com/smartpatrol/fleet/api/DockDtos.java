package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.domain.DockSite;
import com.smartpatrol.fleet.domain.DockStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class DockDtos {
    public record CreateDockRequest(
        @NotBlank String name,
        String code,
        DockStatus status,
        Long vendorId,
        String location,
        String description
    ) {}

    public record UpdateDockRequest(
        String name,
        String code,
        DockStatus status,
        Long vendorId,
        String location,
        String description
    ) {}

    public record DockSyncRequest(
        String code,
        String name,
        DockStatus status,
        Long vendorId,
        String location,
        String description
    ) {}

    public record DockResponse(
        Long id,
        String name,
        String code,
        DockStatus status,
        Long vendorId,
        String location,
        String description
    ) {
        public static DockResponse from(DockSite dock) {
            return new DockResponse(
                dock.getId(),
                dock.getName(),
                dock.getCode(),
                dock.getStatus(),
                dock.getVendorId(),
                dock.getLocation(),
                dock.getDescription()
            );
        }
    }
}
