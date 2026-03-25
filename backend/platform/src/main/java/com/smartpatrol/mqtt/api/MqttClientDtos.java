package com.smartpatrol.mqtt.api;

import com.smartpatrol.mqtt.application.MqttClientService;
import java.time.Instant;

public class MqttClientDtos {
    public record StatusResponse(
        boolean enabled,
        boolean connected,
        String brokerUrl,
        String lastError
    ) {}

    public record PublishRequest(String topic, String payload) {}

    public record SubscribeRequest(String topic) {}

    public record LastMessageResponse(String topic, String payload, Instant receivedAt) {
        public static LastMessageResponse from(MqttClientService.MqttMessageSnapshot snapshot) {
            if (snapshot == null) {
                return null;
            }
            return new LastMessageResponse(snapshot.topic(), snapshot.payload(), snapshot.receivedAt());
        }
    }
}
