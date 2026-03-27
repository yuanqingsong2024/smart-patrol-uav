package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.domain.Vendor;
import com.smartpatrol.fleet.domain.VendorStatus;
import jakarta.validation.constraints.NotBlank;

public class VendorDtos {
    public record CreateVendorRequest(
        @NotBlank String name,
        String code,
        VendorStatus status,
        String contact,
        String phone,
        String description
    ) {}

    public record UpdateVendorRequest(
        String name,
        String code,
        VendorStatus status,
        String contact,
        String phone,
        String description
    ) {}

    public record VendorResponse(
        Long id,
        String name,
        String code,
        VendorStatus status,
        String contact,
        String phone,
        String description
    ) {
        public static VendorResponse from(Vendor vendor) {
            return new VendorResponse(
                vendor.getId(),
                vendor.getName(),
                vendor.getCode(),
                vendor.getStatus(),
                vendor.getContact(),
                vendor.getPhone(),
                vendor.getDescription()
            );
        }
    }
}
