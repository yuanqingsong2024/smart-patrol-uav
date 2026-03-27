package com.smartpatrol.fleet.api;

import com.smartpatrol.fleet.application.OrganizationBindingService;
import com.smartpatrol.fleet.domain.DeviceBindingCode;
import com.smartpatrol.fleet.domain.DeviceOrganizationBinding;
import com.smartpatrol.mqtt.api.MqttPropertyDtos;
import com.smartpatrol.mqtt.application.MqttPropertyService;
import com.smartpatrol.shared.api.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/org-bindings")
public class OrganizationBindingController {
    private final OrganizationBindingService bindingService;
    private final MqttPropertyService mqttPropertyService;

    public OrganizationBindingController(
        OrganizationBindingService bindingService,
        MqttPropertyService mqttPropertyService
    ) {
        this.bindingService = bindingService;
        this.mqttPropertyService = mqttPropertyService;
    }

    @PostMapping("/codes")
    public ApiResponse<OrganizationBindingDtos.BindingCodeResponse> generateCode(
        @Valid @RequestBody OrganizationBindingDtos.GenerateCodeRequest request
    ) {
        DeviceBindingCode code = bindingService.generateCode(request);
        return ApiResponse.ok(OrganizationBindingDtos.BindingCodeResponse.from(code));
    }

    @GetMapping("/codes")
    public ApiResponse<List<OrganizationBindingDtos.BindingCodeResponse>> listCodes(
        @RequestParam(required = false) String deviceSn,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Integer limit
    ) {
        List<OrganizationBindingDtos.BindingCodeResponse> codes = bindingService.listCodes(deviceSn, status, limit).stream()
            .map(OrganizationBindingDtos.BindingCodeResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(codes);
    }

    @GetMapping
    public ApiResponse<List<OrganizationBindingDtos.OrganizationBindingResponse>> listBindings(
        @RequestParam(required = false) String deviceSn,
        @RequestParam(required = false) String organizationId,
        @RequestParam(required = false) String gatewaySn
    ) {
        List<DeviceOrganizationBinding> bindings = bindingService.listBindings(deviceSn, organizationId, gatewaySn);
        List<OrganizationBindingDtos.OrganizationBindingResponse> responses = bindings.stream()
            .map(OrganizationBindingDtos.OrganizationBindingResponse::from)
            .collect(Collectors.toList());
        return ApiResponse.ok(responses);
    }

    @PostMapping("/request/bind-status")
    public ApiResponse<MqttPropertyDtos.PropertySetResponse> requestBindStatus(
        @Valid @RequestBody OrganizationBindingDtos.RequestBindStatus request
    ) {
        List<String> deviceSns = request.deviceSns().stream()
            .filter(sn -> sn != null && !sn.isBlank())
            .collect(Collectors.toList());
        if (deviceSns.isEmpty()) {
            return ApiResponse.error(1001, "deviceSns required");
        }
        Map<String, Object> data = Map.of(
            "devices", deviceSns.stream()
                .map(sn -> Map.of("sn", sn))
                .collect(Collectors.toList())
        );
        return ApiResponse.ok(mqttPropertyService.createRequest(request.gatewaySn(), "airport_bind_status", data));
    }

    @PostMapping("/request/organization-get")
    public ApiResponse<MqttPropertyDtos.PropertySetResponse> requestOrganizationGet(
        @Valid @RequestBody OrganizationBindingDtos.RequestOrganizationGet request
    ) {
        Map<String, Object> data = Map.of(
            "device_binding_code", request.deviceBindingCode(),
            "organization_id", request.organizationId()
        );
        return ApiResponse.ok(mqttPropertyService.createRequest(request.gatewaySn(), "airport_organization_get", data));
    }

    @PostMapping("/request/organization-bind")
    public ApiResponse<MqttPropertyDtos.PropertySetResponse> requestOrganizationBind(
        @Valid @RequestBody OrganizationBindingDtos.RequestOrganizationBind request
    ) {
        List<Map<String, Object>> devices = request.bindDevices().stream()
            .map(item -> {
                java.util.Map<String, Object> map = new java.util.HashMap<>();
                map.put("device_binding_code", item.deviceBindingCode());
                map.put("organization_id", item.organizationId());
                map.put("device_callsign", item.deviceCallsign());
                map.put("sn", item.sn());
                if (item.deviceModelKey() != null) {
                    map.put("device_model_key", item.deviceModelKey());
                }
                return map;
            })
            .collect(Collectors.toList());
        Map<String, Object> data = Map.of("bind_devices", devices);
        return ApiResponse.ok(mqttPropertyService.createRequest(request.gatewaySn(), "airport_organization_bind", data));
    }
}
