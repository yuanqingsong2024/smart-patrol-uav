package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.domain.DeviceBinding;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public class DeviceBindingDtos {
    public record BindRequest(
        @NotNull Long deviceId,
        @NotNull Long dockId,
        String note
    ) {}

    public record UnbindRequest(
        Long bindingId,
        Long deviceId,
        Long dockId,
        String note
    ) {}

    public record BindingResponse(
        Long id,
        Long deviceId,
        Long dockId,
        String status,
        Instant boundAt,
        Instant unboundAt,
        String note
    ) {
        public static BindingResponse from(DeviceBinding binding) {
            return new BindingResponse(
                binding.getId(),
                binding.getDeviceId(),
                binding.getDockId(),
                binding.getStatus(),
                binding.getBoundAt(),
                binding.getUnboundAt(),
                binding.getNote()
            );
        }
    }
}
