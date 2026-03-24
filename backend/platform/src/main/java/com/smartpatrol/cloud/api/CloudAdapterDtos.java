package com.smartpatrol.cloud.api;

import com.smartpatrol.cloud.application.CloudAdapterStatus;

public class CloudAdapterDtos {
    public record StatusResponse(
        boolean enabled,
        boolean mqttEnabled,
        boolean mqttConnected,
        String mqttBroker,
        boolean httpConfigured,
        String httpBaseUrl,
        String lastError
    ) {
        public static StatusResponse from(CloudAdapterStatus status) {
            if (status == null) {
                return new StatusResponse(false, false, false, null, false, null, null);
            }
            return new StatusResponse(
                status.enabled(),
                status.mqttEnabled(),
                status.mqttConnected(),
                status.mqttBroker(),
                status.httpConfigured(),
                status.httpBaseUrl(),
                status.lastError()
            );
        }
    }
}
