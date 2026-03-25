package com.smartpatrol.cloud.application;

public record CloudAdapterStatus(
    boolean enabled,
    boolean credentialsConfigured,
    boolean mqttEnabled,
    boolean mqttConnected,
    String mqttBroker,
    int subscribedTopicCount,
    String lastInboundTopic,
    java.time.Instant lastInboundAt,
    boolean httpConfigured,
    String httpBaseUrl,
    String lastError
) {}
