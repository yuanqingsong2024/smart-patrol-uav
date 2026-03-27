package com.smartpatrol.fleet.api;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.smartpatrol.fleet.application.DeviceService;
import com.smartpatrol.fleet.domain.Device;
import com.smartpatrol.shared.api.ApiResponse;
import com.smartpatrol.shared.api.PageQuery;
import com.smartpatrol.shared.api.PageResponse;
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
@RequestMapping("/api/devices")
public class DeviceController {
    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @GetMapping
    @SaCheckPermission("device.view")
    public ApiResponse<Object> list(@RequestParam(name = "page", required = false) Long page,
                                    @RequestParam(name = "size", required = false) Long size,
                                    @RequestParam(name = "status", required = false) String status,
                                    @RequestParam(name = "keyword", required = false) String keyword) {
        if (page != null || size != null) {
            long p = page == null ? PageQuery.defaultQuery().page() : page;
            long s = size == null ? PageQuery.defaultQuery().size() : size;
            PageResponse<DeviceDtos.DeviceResponse> response = PageResponse.from(
                deviceService.page(p, s, status, keyword).convert(DeviceDtos.DeviceResponse::from)
            );
            return ApiResponse.ok(response);
        }
        List<DeviceDtos.DeviceResponse> devices = deviceService.list(status, keyword).stream()
            .map(DeviceDtos.DeviceResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(devices);
    }

    @GetMapping("/{id}")
    @SaCheckPermission("device.view")
    public ApiResponse<DeviceDtos.DeviceResponse> get(@PathVariable Long id) {
        Device device = deviceService.get(id);
        return ApiResponse.ok(DeviceDtos.DeviceResponse.from(device));
    }

    @PostMapping
    @SaCheckPermission("device.create")
    public ApiResponse<DeviceDtos.DeviceResponse> create(@Valid @RequestBody DeviceDtos.CreateDeviceRequest request) {
        Device device = deviceService.create(request);
        return ApiResponse.ok(DeviceDtos.DeviceResponse.from(device));
    }

    @PostMapping("/{id}")
    @SaCheckPermission("device.update")
    public ApiResponse<DeviceDtos.DeviceResponse> update(
        @PathVariable Long id,
        @RequestBody DeviceDtos.UpdateDeviceRequest request
    ) {
        Device device = deviceService.update(id, request);
        return ApiResponse.ok(DeviceDtos.DeviceResponse.from(device));
    }

    @PostMapping("/{id}/status")
    @SaCheckPermission("device.update")
    public ApiResponse<DeviceDtos.DeviceResponse> updateStatus(
        @PathVariable Long id,
        @RequestBody DeviceDtos.UpdateDeviceStatusRequest request
    ) {
        Device device = deviceService.updateStatus(id, request);
        return ApiResponse.ok(DeviceDtos.DeviceResponse.from(device));
    }

    @PostMapping("/{id}/heartbeat")
    @SaCheckPermission("device.update")
    public ApiResponse<DeviceDtos.DeviceResponse> heartbeat(
        @PathVariable Long id,
        @RequestBody DeviceDtos.DeviceHeartbeatRequest request
    ) {
        Device device = deviceService.heartbeat(id, request);
        return ApiResponse.ok(DeviceDtos.DeviceResponse.from(device));
    }

    @PostMapping("/{id}/delete")
    @SaCheckPermission("device.delete")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        deviceService.delete(id);
        return ApiResponse.ok(null);
    }
}
