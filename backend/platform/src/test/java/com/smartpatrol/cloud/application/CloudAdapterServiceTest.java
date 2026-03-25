package com.smartpatrol.cloud.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartpatrol.mqtt.api.MqttPropertyDtos;
import com.smartpatrol.mqtt.application.MqttPropertyService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CloudAdapterServiceTest {
    @Mock
    private CloudHttpClient httpClient;
    @Mock
    private MqttPropertyService mqttPropertyService;

    private CloudAdapterProperties properties;
    private FakeCloudMqttClient mqttClient;
    private CloudAdapterService cloudAdapterService;

    @BeforeEach
    void setUp() {
        properties = new CloudAdapterProperties();
        properties.setEnabled(true);
        properties.getCredentials().setAppId("app-id");
        properties.getCredentials().setAppKey("app-key");
        properties.getCredentials().setAppSecret("app-secret");
        properties.getCredentials().setAppLicense("app-license");
        properties.getHttp().setBaseUrl("https://cloud.example.com");
        properties.getMqtt().setEnabled(true);
        properties.getMqtt().setBrokerUrl("ssl://broker.example.com:8883");
        properties.getMqtt().setDefaultTopics("thing/product/gateway-001/osd, thing/product/gateway-001/status");
        mqttClient = new FakeCloudMqttClient();
        cloudAdapterService = new CloudAdapterService(
            properties,
            mqttClient,
            httpClient,
            mqttPropertyService,
            new ObjectMapper()
        );
    }

    @Test
    void startShouldConnectSubscribeAndExposeObservedStatus() {
        cloudAdapterService.start();

        assertTrue(mqttClient.connected);
        assertEquals(List.of(
            "thing/product/gateway-001/osd",
            "thing/product/gateway-001/status"
        ), mqttClient.subscribedTopics);

        Instant beforeMessage = Instant.now();
        mqttClient.emit(
            "thing/product/gateway-001/osd",
            "{\"gateway\":\"gateway-001\",\"data\":{}}".getBytes(StandardCharsets.UTF_8)
        );

        verify(mqttPropertyService).ingest(any(MqttPropertyDtos.IngestRequest.class));
        CloudAdapterStatus status = cloudAdapterService.status();
        assertTrue(status.enabled());
        assertTrue(status.credentialsConfigured());
        assertTrue(status.mqttEnabled());
        assertTrue(status.mqttConnected());
        assertEquals(2, status.subscribedTopicCount());
        assertEquals("thing/product/gateway-001/osd", status.lastInboundTopic());
        assertNotNull(status.lastInboundAt());
        assertTrue(!status.lastInboundAt().isBefore(beforeMessage));
        assertNull(status.lastError());
    }

    @Test
    void statusShouldExposeMissingCredentialsAndNoSubscriptionsWhenMqttDisabled() {
        CloudAdapterProperties localProperties = new CloudAdapterProperties();
        localProperties.setEnabled(true);
        localProperties.getHttp().setBaseUrl("https://cloud.example.com");
        FakeCloudMqttClient localClient = new FakeCloudMqttClient();
        CloudAdapterService localService = new CloudAdapterService(
            localProperties,
            localClient,
            httpClient,
            mqttPropertyService,
            new ObjectMapper()
        );

        localService.start();
        CloudAdapterStatus status = localService.status();

        assertFalse(status.credentialsConfigured());
        assertFalse(status.mqttEnabled());
        assertFalse(status.mqttConnected());
        assertEquals(0, status.subscribedTopicCount());
        assertNull(status.lastInboundTopic());
    }

    private static class FakeCloudMqttClient implements CloudMqttClient {
        private CloudMqttMessageHandler handler;
        private boolean connected;
        private final List<String> subscribedTopics = new ArrayList<>();

        @Override
        public void setMessageHandler(CloudMqttMessageHandler messageHandler) {
            this.handler = messageHandler;
        }

        @Override
        public void connect(CloudAdapterProperties.Mqtt config) {
            this.connected = true;
        }

        @Override
        public void disconnect() {
            this.connected = false;
        }

        @Override
        public void publish(String topic, byte[] payload) {
            // 测试场景无需实现
        }

        @Override
        public void subscribe(String topic) {
            subscribedTopics.add(topic);
        }

        @Override
        public boolean isConnected() {
            return connected;
        }

        @Override
        public String getLastError() {
            return null;
        }

        private void emit(String topic, byte[] payload) {
            if (handler != null) {
                handler.onMessage(topic, payload);
            }
        }
    }
}
