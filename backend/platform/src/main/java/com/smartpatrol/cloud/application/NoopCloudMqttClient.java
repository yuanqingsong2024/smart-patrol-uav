package com.smartpatrol.cloud.application;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "cloud.adapter.mqtt", name = "enabled", havingValue = "false", matchIfMissing = true)
public class NoopCloudMqttClient implements CloudMqttClient {
    private static final Logger log = LoggerFactory.getLogger(NoopCloudMqttClient.class);
    private volatile String lastError;

    @Override
    public void setMessageHandler(CloudMqttMessageHandler messageHandler) {
        // noop
    }

    @Override
    public void connect(CloudAdapterProperties.Mqtt config) {
        log.info("Cloud MQTT client is not configured. brokerUrl={}, clientId={}",
            config == null ? null : config.getBrokerUrl(),
            config == null ? null : config.getClientId());
    }

    @Override
    public void disconnect() {
        log.info("Cloud MQTT client disconnect (noop).");
    }

    @Override
    public void publish(String topic, byte[] payload) {
        log.debug("Cloud MQTT publish noop. topic={}, size={}", topic, payload == null ? 0 : payload.length);
    }

    @Override
    public void subscribe(String topic) {
        log.debug("Cloud MQTT subscribe noop. topic={}", topic);
    }

    @Override
    public boolean isConnected() {
        return false;
    }

    @Override
    public String getLastError() {
        return lastError;
    }
}
