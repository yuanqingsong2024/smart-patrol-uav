package com.smartpatrol.cloud.application;

@FunctionalInterface
public interface CloudMqttMessageHandler {
    void onMessage(String topic, byte[] payload);
}
