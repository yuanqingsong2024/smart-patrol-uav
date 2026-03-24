package com.smartpatrol.cloud.application;

public record CloudAdapterStatus(
    boolean enabled,
    boolean mqttEnabled,
    boolean mqttConnected,
    String mqttBroker,
    boolean httpConfigured,
    String httpBaseUrl,
    String lastError
) {}
