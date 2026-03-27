package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.application.DeviceAssetService;
import com.smartpatrol.shared.api.ApiResponse;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/device-assets")
public class DeviceAssetController {
    private final DeviceAssetService assetService;

    public DeviceAssetController(DeviceAssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping
    public ApiResponse<List<DeviceAssetDtos.DeviceAssetResponse>> list(
        @RequestParam(required = false) String gatewaySn,
        @RequestParam(required = false) String deviceSn,
        @RequestParam(required = false) String role
    ) {
        return ApiResponse.ok(
            assetService.list(gatewaySn, deviceSn, role).stream()
                .map(DeviceAssetDtos.DeviceAssetResponse::from)
                .collect(Collectors.toList())
        );
    }
}
