package com.smartpatrol.cloud.application;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "cloud.adapter")
public class CloudAdapterProperties {
    private boolean enabled = false;
    private final Credentials credentials = new Credentials();
    private final Http http = new Http();
    private final Mqtt mqtt = new Mqtt();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Credentials getCredentials() {
        return credentials;
    }

    public Http getHttp() {
        return http;
    }

    public Mqtt getMqtt() {
        return mqtt;
    }

    public static class Credentials {
        private String appId;
        private String appKey;
        private String appSecret;
        private String appLicense;

        public String getAppId() {
            return appId;
        }

        public void setAppId(String appId) {
            this.appId = appId;
        }

        public String getAppKey() {
            return appKey;
        }

        public void setAppKey(String appKey) {
            this.appKey = appKey;
        }

        public String getAppSecret() {
            return appSecret;
        }

        public void setAppSecret(String appSecret) {
            this.appSecret = appSecret;
        }

        public String getAppLicense() {
            return appLicense;
        }

        public void setAppLicense(String appLicense) {
            this.appLicense = appLicense;
        }
    }

    public static class Http {
        private String baseUrl;
        private int connectTimeoutSeconds = 10;
        private int requestTimeoutSeconds = 15;

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public int getConnectTimeoutSeconds() {
            return connectTimeoutSeconds;
        }

        public void setConnectTimeoutSeconds(int connectTimeoutSeconds) {
            this.connectTimeoutSeconds = connectTimeoutSeconds;
        }

        public int getRequestTimeoutSeconds() {
            return requestTimeoutSeconds;
        }

        public void setRequestTimeoutSeconds(int requestTimeoutSeconds) {
            this.requestTimeoutSeconds = requestTimeoutSeconds;
        }
    }

    public static class Mqtt {
        private boolean enabled = false;
        private String brokerUrl;
        private String clientId;
        private String username;
        private String password;
        private String defaultTopics;
        private boolean ssl = true;
        private int keepAliveSeconds = 60;
        private int qos = 1;
        private boolean cleanSession = true;
        private int reconnectInitialSeconds = 2;
        private int reconnectMaxSeconds = 30;
        private double reconnectMultiplier = 2.0;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getBrokerUrl() {
            return brokerUrl;
        }

        public void setBrokerUrl(String brokerUrl) {
            this.brokerUrl = brokerUrl;
        }

        public String getClientId() {
            return clientId;
        }

        public void setClientId(String clientId) {
            this.clientId = clientId;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }

        public String getDefaultTopics() {
            return defaultTopics;
        }

        public void setDefaultTopics(String defaultTopics) {
            this.defaultTopics = defaultTopics;
        }

        public boolean isSsl() {
            return ssl;
        }

        public void setSsl(boolean ssl) {
            this.ssl = ssl;
        }

        public int getKeepAliveSeconds() {
            return keepAliveSeconds;
        }

        public void setKeepAliveSeconds(int keepAliveSeconds) {
            this.keepAliveSeconds = keepAliveSeconds;
        }

        public int getQos() {
            return qos;
        }

        public void setQos(int qos) {
            this.qos = qos;
        }

        public boolean isCleanSession() {
            return cleanSession;
        }

        public void setCleanSession(boolean cleanSession) {
            this.cleanSession = cleanSession;
        }

        public int getReconnectInitialSeconds() {
            return reconnectInitialSeconds;
        }

        public void setReconnectInitialSeconds(int reconnectInitialSeconds) {
            this.reconnectInitialSeconds = reconnectInitialSeconds;
        }

        public int getReconnectMaxSeconds() {
            return reconnectMaxSeconds;
        }

        public void setReconnectMaxSeconds(int reconnectMaxSeconds) {
            this.reconnectMaxSeconds = reconnectMaxSeconds;
        }

        public double getReconnectMultiplier() {
            return reconnectMultiplier;
        }

        public void setReconnectMultiplier(double reconnectMultiplier) {
            this.reconnectMultiplier = reconnectMultiplier;
        }
    }
}
