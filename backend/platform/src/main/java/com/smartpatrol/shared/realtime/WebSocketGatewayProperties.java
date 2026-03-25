package com.smartpatrol.shared.realtime;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "realtime.gateway")
public class WebSocketGatewayProperties {
    private boolean authRequired = false;
    private int maxSubscriptions = 20;
    private int maxMessagesPerSecond = 20;
    private int backlogSize = 200;
    private int alertSuppressionSeconds = 5;

    public boolean isAuthRequired() {
        return authRequired;
    }

    public void setAuthRequired(boolean authRequired) {
        this.authRequired = authRequired;
    }

    public int getMaxSubscriptions() {
        return maxSubscriptions;
    }

    public void setMaxSubscriptions(int maxSubscriptions) {
        this.maxSubscriptions = maxSubscriptions;
    }

    public int getMaxMessagesPerSecond() {
        return maxMessagesPerSecond;
    }

    public void setMaxMessagesPerSecond(int maxMessagesPerSecond) {
        this.maxMessagesPerSecond = maxMessagesPerSecond;
    }

    public int getBacklogSize() {
        return backlogSize;
    }

    public void setBacklogSize(int backlogSize) {
        this.backlogSize = backlogSize;
    }

    public int getAlertSuppressionSeconds() {
        return alertSuppressionSeconds;
    }

    public void setAlertSuppressionSeconds(int alertSuppressionSeconds) {
        this.alertSuppressionSeconds = alertSuppressionSeconds;
    }
}
