package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.domain.DeviceBindingCode;
import com.smartpatrol.fleet.domain.DeviceOrganizationBinding;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.time.Instant;
import java.util.List;

public class OrganizationBindingDtos {
    public record GenerateCodeRequest(
        @NotBlank String deviceSn,
        Long ttlSeconds
    ) {}

    public record BindingCodeResponse(
        Long id,
        String deviceSn,
        String bindingCode,
        String status,
        Instant expiresAt,
        Instant createdAt
    ) {
        public static BindingCodeResponse from(DeviceBindingCode code) {
            return new BindingCodeResponse(
                code.getId(),
                code.getDeviceSn(),
                code.getBindingCode(),
                code.getStatus(),
                code.getExpiresAt(),
                code.getCreatedAt()
            );
        }
    }

    public record OrganizationBindingResponse(
        Long id,
        String deviceSn,
        String gatewaySn,
        String organizationId,
        String organizationName,
        String deviceCallsign,
        Boolean bound,
        Instant lastReportedAt
    ) {
        public static OrganizationBindingResponse from(DeviceOrganizationBinding binding) {
            return new OrganizationBindingResponse(
                binding.getId(),
                binding.getDeviceSn(),
                binding.getGatewaySn(),
                binding.getOrganizationId(),
                binding.getOrganizationName(),
                binding.getDeviceCallsign(),
                binding.getBound(),
                binding.getLastReportedAt()
            );
        }
    }

    public record RequestBindStatus(
        @NotBlank String gatewaySn,
        @NotEmpty List<String> deviceSns
    ) {}

    public record RequestOrganizationGet(
        @NotBlank String gatewaySn,
        @NotBlank String deviceBindingCode,
        @NotBlank String organizationId
    ) {}

    public record BindDeviceRequest(
        @NotBlank String deviceBindingCode,
        @NotBlank String organizationId,
        @NotBlank String deviceCallsign,
        @NotBlank String sn,
        String deviceModelKey
    ) {}

    public record RequestOrganizationBind(
        @NotBlank String gatewaySn,
        @NotEmpty List<BindDeviceRequest> bindDevices
    ) {}

    public record BindingStatusItem(
        String sn,
        Boolean isDeviceBindOrganization,
        String organizationId,
        String organizationName,
        String deviceCallsign
    ) {}
}
