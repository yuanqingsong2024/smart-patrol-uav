package com.smartpatrol.cloud.api;

import com.smartpatrol.cloud.application.CloudAdapterStatus;

public class CloudAdapterDtos {
    public record StatusResponse(
        boolean enabled,
        boolean credentialsConfigured,
        boolean mqttEnabled,
        boolean mqttConnected,
        String mqttBroker,
        int subscribedTopicCount,
        String lastInboundTopic,
        java.time.Instant lastInboundAt,
        boolean httpConfigured,
        String httpBaseUrl,
        String lastError
    ) {
        public static StatusResponse from(CloudAdapterStatus status) {
            if (status == null) {
                return new StatusResponse(false, false, false, false, null, 0, null, null, false, null, null);
            }
            return new StatusResponse(
                status.enabled(),
                status.credentialsConfigured(),
                status.mqttEnabled(),
                status.mqttConnected(),
                status.mqttBroker(),
                status.subscribedTopicCount(),
                status.lastInboundTopic(),
                status.lastInboundAt(),
                status.httpConfigured(),
                status.httpBaseUrl(),
                status.lastError()
            );
        }
    }
}
