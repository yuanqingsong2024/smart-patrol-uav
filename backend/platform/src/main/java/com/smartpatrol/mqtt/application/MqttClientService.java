package com.smartpatrol.mqtt.application;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.IMqttToken;
import org.eclipse.paho.client.mqttv3.MqttAsyncClient;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

@Service
public class MqttClientService {
    private static final Logger log = LoggerFactory.getLogger(MqttClientService.class);

    private final MqttClientProperties properties;
    private volatile MqttAsyncClient client;
    private volatile String lastError;
    private final Map<String, MqttMessageSnapshot> lastMessages = new ConcurrentHashMap<>();

    public MqttClientService(MqttClientProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void start() {
        if (!properties.isEnabled()) {
            log.info("MQTT client disabled.");
            return;
        }
        connect();
        subscribeDefaultTopics();
    }

    @PreDestroy
    public void stop() {
        disconnect();
    }

    public synchronized void connect() {
        if (properties.getBrokerUrl() == null || properties.getBrokerUrl().isBlank()) {
            lastError = "mqtt.client.broker-url not configured";
            log.warn("MQTT brokerUrl missing.");
            return;
        }
        try {
            if (client != null && client.isConnected()) {
                return;
            }
            if (client != null) {
                client.close();
            }
            String clientId = properties.getClientId();
            if (clientId == null || clientId.isBlank()) {
                clientId = "smart-patrol-mqtt-" + UUID.randomUUID();
            }
            client = new MqttAsyncClient(properties.getBrokerUrl(), clientId, new MemoryPersistence());
            client.setCallback(buildCallback());
            IMqttToken token = client.connect(buildOptions());
            token.waitForCompletion();
            lastError = null;
            log.info("MQTT client connected. brokerUrl={}, clientId={}", properties.getBrokerUrl(), clientId);
        } catch (MqttException ex) {
            lastError = ex.getMessage();
            log.error("MQTT client connect failed", ex);
        }
    }

    public synchronized void disconnect() {
        if (client == null) {
            return;
        }
        try {
            if (client.isConnected()) {
                client.disconnect().waitForCompletion();
            }
            client.close();
        } catch (MqttException ex) {
            lastError = ex.getMessage();
            log.warn("MQTT client disconnect failed", ex);
        } finally {
            client = null;
        }
    }

    public boolean isConnected() {
        return client != null && client.isConnected();
    }

    public String getLastError() {
        return lastError;
    }

    public void publish(String topic, String payload) {
        if (!isConnected()) {
            lastError = "MQTT client not connected";
            throw new IllegalStateException("MQTT client not connected");
        }
        try {
            byte[] bytes = payload == null ? new byte[0] : payload.getBytes(StandardCharsets.UTF_8);
            MqttMessage message = new MqttMessage(bytes);
            message.setQos(resolveQos());
            client.publish(topic, message).waitForCompletion();
        } catch (MqttException ex) {
            lastError = ex.getMessage();
            throw new IllegalStateException("MQTT publish failed", ex);
        }
    }

    public void subscribe(String topic) {
        if (!isConnected()) {
            lastError = "MQTT client not connected";
            throw new IllegalStateException("MQTT client not connected");
        }
        try {
            client.subscribe(topic, resolveQos()).waitForCompletion();
        } catch (MqttException ex) {
            lastError = ex.getMessage();
            throw new IllegalStateException("MQTT subscribe failed", ex);
        }
    }

    public MqttMessageSnapshot getLastMessage(String topic) {
        return lastMessages.get(topic);
    }

    private void subscribeDefaultTopics() {
        String topics = properties.getDefaultTopics();
        if (topics == null || topics.isBlank()) {
            return;
        }
        Stream<String> stream = Arrays.stream(topics.split(","))
            .map(String::trim)
            .filter(value -> !value.isBlank());
        stream.forEach(topic -> {
            try {
                subscribe(topic);
            } catch (Exception ex) {
                log.warn("MQTT subscribe failed. topic={}", topic, ex);
            }
        });
    }

    private MqttConnectOptions buildOptions() {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setAutomaticReconnect(true);
        options.setCleanSession(properties.isCleanSession());
        options.setKeepAliveInterval(Math.max(10, properties.getKeepAliveSeconds()));
        String username = properties.getUsername();
        if (username != null && !username.isBlank()) {
            options.setUserName(username.trim());
        }
        String password = properties.getPassword();
        if (password != null && !password.isBlank()) {
            options.setPassword(password.trim().toCharArray());
        }
        return options;
    }

    private int resolveQos() {
        int qos = properties.getQos();
        if (qos < 0 || qos > 2) {
            return 1;
        }
        return qos;
    }

    private MqttCallback buildCallback() {
        return new MqttCallback() {
            @Override
            public void connectionLost(Throwable cause) {
                lastError = cause == null ? "connection lost" : cause.getMessage();
                log.warn("MQTT connection lost", cause);
            }

            @Override
            public void messageArrived(String topic, MqttMessage message) {
                String payload = message == null ? "" : new String(message.getPayload(), StandardCharsets.UTF_8);
                lastMessages.put(topic, new MqttMessageSnapshot(topic, payload, Instant.now()));
            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {
                // ignore
            }
        };
    }

    public record MqttMessageSnapshot(String topic, String payload, Instant receivedAt) {}
}
