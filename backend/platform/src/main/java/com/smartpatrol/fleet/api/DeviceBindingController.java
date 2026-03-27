package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.application.DeviceBindingService;
import com.smartpatrol.fleet.domain.DeviceBinding;
import com.smartpatrol.shared.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/device-bindings")
public class DeviceBindingController {
    private final DeviceBindingService bindingService;

    public DeviceBindingController(DeviceBindingService bindingService) {
        this.bindingService = bindingService;
    }

    @GetMapping
    public ApiResponse<List<DeviceBindingDtos.BindingResponse>> list(
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Long deviceId,
        @RequestParam(required = false) Long dockId
    ) {
        List<DeviceBindingDtos.BindingResponse> bindings = bindingService.list(status, deviceId, dockId).stream()
            .map(DeviceBindingDtos.BindingResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(bindings);
    }

    @PostMapping
    public ApiResponse<DeviceBindingDtos.BindingResponse> bind(@Valid @RequestBody DeviceBindingDtos.BindRequest request) {
        DeviceBinding binding = bindingService.bind(request);
        return ApiResponse.ok(DeviceBindingDtos.BindingResponse.from(binding));
    }

    @PostMapping("/unbind")
    public ApiResponse<DeviceBindingDtos.BindingResponse> unbind(
        @RequestBody DeviceBindingDtos.UnbindRequest request
    ) {
        DeviceBinding binding = bindingService.unbind(request);
        return ApiResponse.ok(DeviceBindingDtos.BindingResponse.from(binding));
    }
}
