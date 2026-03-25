package com.smartpatrol.cloud.application;

public interface CloudMqttClient {
    void setMessageHandler(CloudMqttMessageHandler messageHandler);

    void connect(CloudAdapterProperties.Mqtt config);

    void disconnect();

    void publish(String topic, byte[] payload);

    void subscribe(String topic);

    boolean isConnected();

    String getLastError();
}
