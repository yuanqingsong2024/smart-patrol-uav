package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.application.VendorService;
import com.smartpatrol.fleet.domain.Vendor;
import com.smartpatrol.shared.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/vendors")
public class VendorController {
    private final VendorService vendorService;

    public VendorController(VendorService vendorService) {
        this.vendorService = vendorService;
    }

    @GetMapping
    public ApiResponse<List<VendorDtos.VendorResponse>> list(
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String keyword
    ) {
        List<VendorDtos.VendorResponse> vendors = vendorService.list(status, keyword).stream()
            .map(VendorDtos.VendorResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(vendors);
    }

    @GetMapping("/{id}")
    public ApiResponse<VendorDtos.VendorResponse> get(@PathVariable Long id) {
        Vendor vendor = vendorService.get(id);
        return ApiResponse.ok(VendorDtos.VendorResponse.from(vendor));
    }

    @PostMapping
    public ApiResponse<VendorDtos.VendorResponse> create(@Valid @RequestBody VendorDtos.CreateVendorRequest request) {
        Vendor vendor = vendorService.create(request);
        return ApiResponse.ok(VendorDtos.VendorResponse.from(vendor));
    }

    @PostMapping("/{id}")
    public ApiResponse<VendorDtos.VendorResponse> update(
        @PathVariable Long id,
        @RequestBody VendorDtos.UpdateVendorRequest request
    ) {
        Vendor vendor = vendorService.update(id, request);
        return ApiResponse.ok(VendorDtos.VendorResponse.from(vendor));
    }

    @PostMapping("/{id}/delete")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        vendorService.delete(id);
        return ApiResponse.ok(null);
    }
}
