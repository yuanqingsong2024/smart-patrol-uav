package com.smartpatrol.cloud.application;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class CloudAdapterService {
    private static final Logger log = LoggerFactory.getLogger(CloudAdapterService.class);

    private final CloudAdapterProperties properties;
    private final CloudMqttClient mqttClient;
    private final CloudHttpClient httpClient;

    private volatile String lastError;

    public CloudAdapterService(CloudAdapterProperties properties, CloudMqttClient mqttClient, CloudHttpClient httpClient) {
        this.properties = properties;
        this.mqttClient = mqttClient;
        this.httpClient = httpClient;
    }

    @PostConstruct
    public void start() {
        if (!properties.isEnabled()) {
            log.info("Cloud adapter disabled.");
            return;
        }
        if (properties.getMqtt().isEnabled()) {
            try {
                mqttClient.connect(properties.getMqtt());
            } catch (Exception ex) {
                lastError = ex.getMessage();
                log.error("Cloud MQTT connect failed", ex);
            }
        }
        log.info("Cloud adapter started.");
    }

    @PreDestroy
    public void stop() {
        if (!properties.isEnabled()) {
            return;
        }
        mqttClient.disconnect();
        log.info("Cloud adapter stopped.");
    }

    public CloudAdapterStatus status() {
        boolean enabled = properties.isEnabled();
        boolean mqttEnabled = properties.getMqtt().isEnabled();
        String broker = properties.getMqtt().getBrokerUrl();
        boolean httpConfigured = properties.getHttp().getBaseUrl() != null
            && !properties.getHttp().getBaseUrl().isBlank();
        String httpBaseUrl = properties.getHttp().getBaseUrl();
        String error = mqttClient.getLastError();
        if (error == null || error.isBlank()) {
            error = lastError;
        }
        return new CloudAdapterStatus(
            enabled,
            mqttEnabled,
            mqttClient.isConnected(),
            broker,
            httpConfigured,
            httpBaseUrl,
            error
        );
    }
}
