package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.domain.Device;
import com.smartpatrol.fleet.domain.DeviceStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public class DeviceDtos {
    public record CreateDeviceRequest(
        @NotBlank String serialNumber,
        String name,
        DeviceStatus status,
        @Min(0) @Max(100) Integer batteryLevel
    ) {}

    public record UpdateDeviceRequest(
        String serialNumber,
        String name,
        DeviceStatus status,
        @Min(0) @Max(100) Integer batteryLevel
    ) {}

    public record UpdateDeviceStatusRequest(
        DeviceStatus status,
        @Min(0) @Max(100) Integer batteryLevel,
        String healthStatus,
        Instant lastSeenAt
    ) {}

    public record DeviceHeartbeatRequest(
        Boolean online,
        DeviceStatus status,
        @Min(0) @Max(100) Integer batteryLevel,
        String healthStatus,
        Instant reportedAt
    ) {}

    public record DeviceResponse(
        Long id,
        String serialNumber,
        String name,
        DeviceStatus status,
        Integer batteryLevel,
        String healthStatus,
        Instant lastSeenAt
    ) {
        public static DeviceResponse from(Device device) {
            return new DeviceResponse(
                device.getId(),
                device.getSerialNumber(),
                device.getName(),
                device.getStatus(),
                device.getBatteryLevel(),
                device.getHealthStatus(),
                device.getLastSeenAt()
            );
        }
    }
}
