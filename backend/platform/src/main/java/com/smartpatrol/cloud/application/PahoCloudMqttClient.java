package com.smartpatrol.cloud.application;

import org.eclipse.paho.client.mqttv3.IMqttToken;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttAsyncClient;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "cloud.adapter.mqtt", name = "enabled", havingValue = "true")
public class PahoCloudMqttClient implements CloudMqttClient {
    private static final Logger log = LoggerFactory.getLogger(PahoCloudMqttClient.class);

    private volatile MqttAsyncClient client;
    private volatile CloudAdapterProperties.Mqtt config;
    private volatile String lastError;
    private volatile CloudMqttMessageHandler messageHandler;

    @Override
    public void setMessageHandler(CloudMqttMessageHandler messageHandler) {
        this.messageHandler = messageHandler;
    }

    @Override
    public synchronized void connect(CloudAdapterProperties.Mqtt config) {
        this.config = config;
        if (config == null || config.getBrokerUrl() == null || config.getBrokerUrl().isBlank()) {
            lastError = "MQTT brokerUrl not configured";
            log.warn("Cloud MQTT brokerUrl missing.");
            return;
        }
        try {
            if (client != null && client.isConnected()) {
                return;
            }
            if (client != null) {
                client.close();
            }
            String clientId = config.getClientId();
            if (clientId == null || clientId.isBlank()) {
                clientId = "smart-patrol-" + UUID.randomUUID();
            }
            client = new MqttAsyncClient(config.getBrokerUrl(), clientId, new MemoryPersistence());
            client.setCallback(buildCallback());
            MqttConnectOptions options = buildOptions(config);
            IMqttToken token = client.connect(options);
            token.waitForCompletion();
            lastError = null;
            log.info("Cloud MQTT connected. brokerUrl={}, clientId={}", config.getBrokerUrl(), clientId);
        } catch (MqttException ex) {
            lastError = ex.getMessage();
            log.error("Cloud MQTT connect failed", ex);
        }
    }

    @Override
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
            log.warn("Cloud MQTT disconnect failed", ex);
        } finally {
            client = null;
        }
    }

    @Override
    public void publish(String topic, byte[] payload) {
        if (client == null || !client.isConnected()) {
            lastError = "MQTT client not connected";
            log.warn("Cloud MQTT publish skipped. topic={}", topic);
            return;
        }
        try {
            MqttMessage message = new MqttMessage(payload == null ? new byte[0] : payload);
            message.setQos(resolveQos());
            client.publish(topic, message).waitForCompletion();
        } catch (MqttException ex) {
            lastError = ex.getMessage();
            log.error("Cloud MQTT publish failed. topic={}", topic, ex);
        }
    }

    @Override
    public void subscribe(String topic) {
        if (client == null || !client.isConnected()) {
            lastError = "MQTT client not connected";
            log.warn("Cloud MQTT subscribe skipped. topic={}", topic);
            return;
        }
        try {
            client.subscribe(topic, resolveQos()).waitForCompletion();
        } catch (MqttException ex) {
            lastError = ex.getMessage();
            log.error("Cloud MQTT subscribe failed. topic={}", topic, ex);
        }
    }

    @Override
    public boolean isConnected() {
        return client != null && client.isConnected();
    }

    @Override
    public String getLastError() {
        return lastError;
    }

    private MqttCallback buildCallback() {
        return new MqttCallback() {
            @Override
            public void connectionLost(Throwable cause) {
                lastError = cause == null ? "MQTT connection lost" : cause.getMessage();
                if (cause != null) {
                    log.warn("Cloud MQTT connection lost", cause);
                } else {
                    log.warn("Cloud MQTT connection lost");
                }
            }

            @Override
            public void messageArrived(String topic, MqttMessage message) {
                CloudMqttMessageHandler handler = messageHandler;
                if (handler == null) {
                    return;
                }
                byte[] payload = message == null ? new byte[0] : message.getPayload();
                handler.onMessage(topic, payload == null ? new byte[0] : payload);
            }

            @Override
            public void deliveryComplete(IMqttDeliveryToken token) {
                // 发布回执当前不额外处理
            }
        };
    }

    private MqttConnectOptions buildOptions(CloudAdapterProperties.Mqtt config) {
        MqttConnectOptions options = new MqttConnectOptions();
        options.setAutomaticReconnect(true);
        options.setCleanSession(config.isCleanSession());
        options.setKeepAliveInterval(Math.max(10, config.getKeepAliveSeconds()));
        String username = config.getUsername();
        if (username != null && !username.isBlank()) {
            options.setUserName(username.trim());
        }
        String password = config.getPassword();
        if (password != null && !password.isBlank()) {
            options.setPassword(password.trim().toCharArray());
        }
        return options;
    }

    private int resolveQos() {
        if (config == null) {
            return 1;
        }
        int qos = config.getQos();
        if (qos < 0 || qos > 2) {
            return 1;
        }
        return qos;
    }
}
