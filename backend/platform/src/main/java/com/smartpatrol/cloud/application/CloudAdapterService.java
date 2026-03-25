package com.smartpatrol.cloud.application;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartpatrol.mqtt.api.MqttPropertyDtos;
import com.smartpatrol.mqtt.application.MqttPropertyService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class CloudAdapterService {
    private static final Logger log = LoggerFactory.getLogger(CloudAdapterService.class);

    private final CloudAdapterProperties properties;
    private final CloudMqttClient mqttClient;
    private final CloudHttpClient httpClient;
    private final MqttPropertyService mqttPropertyService;
    private final ObjectMapper objectMapper;

    private volatile String lastError;
    private volatile Instant lastInboundAt;
    private volatile String lastInboundTopic;
    private volatile int subscribedTopicCount;

    public CloudAdapterService(
        CloudAdapterProperties properties,
        CloudMqttClient mqttClient,
        CloudHttpClient httpClient,
        MqttPropertyService mqttPropertyService,
        ObjectMapper objectMapper
    ) {
        this.properties = properties;
        this.mqttClient = mqttClient;
        this.httpClient = httpClient;
        this.mqttPropertyService = mqttPropertyService;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void start() {
        if (!properties.isEnabled()) {
            log.info("Cloud adapter disabled.");
            return;
        }
        if (properties.getMqtt().isEnabled()) {
            try {
                mqttClient.setMessageHandler(this::handleInboundMessage);
                mqttClient.connect(properties.getMqtt());
                subscribeDefaultTopics();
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
        boolean credentialsConfigured = isCredentialsConfigured();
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
            credentialsConfigured,
            mqttEnabled,
            mqttClient.isConnected(),
            broker,
            subscribedTopicCount,
            lastInboundTopic,
            lastInboundAt,
            httpConfigured,
            httpBaseUrl,
            error
        );
    }

    private void subscribeDefaultTopics() {
        List<String> topics = resolveDefaultTopics();
        subscribedTopicCount = 0;
        if (!mqttClient.isConnected()) {
            return;
        }
        for (String topic : topics) {
            mqttClient.subscribe(topic);
            subscribedTopicCount += 1;
        }
    }

    private List<String> resolveDefaultTopics() {
        String configured = properties.getMqtt().getDefaultTopics();
        if (configured == null || configured.isBlank()) {
            return List.of();
        }
        return configured.lines()
            .flatMap(line -> java.util.Arrays.stream(line.split(",")))
            .map(String::trim)
            .filter(value -> !value.isBlank())
            .distinct()
            .toList();
    }

    private void handleInboundMessage(String topic, byte[] payload) {
        lastInboundTopic = topic;
        lastInboundAt = Instant.now();
        try {
            Map<String, Object> body = objectMapper.readValue(
                payload == null ? new byte[0] : payload,
                new TypeReference<Map<String, Object>>() {}
            );
            mqttPropertyService.ingest(new MqttPropertyDtos.IngestRequest(topic, body, lastInboundAt));
            lastError = null;
        } catch (Exception ex) {
            lastError = "Cloud MQTT message ingest failed: " + ex.getMessage();
            log.error("Cloud MQTT message ingest failed. topic={}, payload={}", topic,
                payload == null ? "" : new String(payload, StandardCharsets.UTF_8), ex);
        }
    }

    private boolean isCredentialsConfigured() {
        CloudAdapterProperties.Credentials credentials = properties.getCredentials();
        if (credentials == null) {
            return false;
        }
        return hasText(credentials.getAppId())
            && hasText(credentials.getAppKey())
            && hasText(credentials.getAppSecret())
            && hasText(credentials.getAppLicense());
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
