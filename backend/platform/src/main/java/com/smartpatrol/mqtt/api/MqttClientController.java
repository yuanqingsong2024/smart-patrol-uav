package com.smartpatrol.mqtt.api;

import cn.dev33.satoken.annotation.SaCheckLogin;
import com.smartpatrol.mqtt.application.MqttClientProperties;
import com.smartpatrol.mqtt.application.MqttClientService;
import com.smartpatrol.shared.api.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mqtt/client")
public class MqttClientController {
    private final MqttClientService clientService;
    private final MqttClientProperties properties;

    public MqttClientController(MqttClientService clientService, MqttClientProperties properties) {
        this.clientService = clientService;
        this.properties = properties;
    }

    @GetMapping("/status")
    @SaCheckLogin
    public ApiResponse<MqttClientDtos.StatusResponse> status() {
        return ApiResponse.ok(new MqttClientDtos.StatusResponse(
            properties.isEnabled(),
            clientService.isConnected(),
            properties.getBrokerUrl(),
            clientService.getLastError()
        ));
    }

    @PostMapping("/publish")
    @SaCheckLogin
    public ApiResponse<Void> publish(@RequestBody MqttClientDtos.PublishRequest request) {
        clientService.publish(request.topic(), request.payload());
        return ApiResponse.ok(null);
    }

    @PostMapping("/subscribe")
    @SaCheckLogin
    public ApiResponse<Void> subscribe(@RequestBody MqttClientDtos.SubscribeRequest request) {
        clientService.subscribe(request.topic());
        return ApiResponse.ok(null);
    }

    @GetMapping("/last-message")
    @SaCheckLogin
    public ApiResponse<MqttClientDtos.LastMessageResponse> lastMessage(@RequestParam("topic") String topic) {
        return ApiResponse.ok(MqttClientDtos.LastMessageResponse.from(clientService.getLastMessage(topic)));
    }
}
