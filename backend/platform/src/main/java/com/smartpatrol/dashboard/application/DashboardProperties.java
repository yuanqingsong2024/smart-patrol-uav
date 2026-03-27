package com.smartpatrol.dashboard.application;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "dashboard")
public class DashboardProperties {
    private boolean cacheEnabled = true;
    private int metricsCacheTtlSeconds = 15;
    private String weatherCondition = "晴转多云";
    private int weatherMinTemperature = 20;
    private int weatherMaxTemperature = 28;
    private String weatherIcon = "☁";

    public boolean isCacheEnabled() {
        return cacheEnabled;
    }

    public void setCacheEnabled(boolean cacheEnabled) {
        this.cacheEnabled = cacheEnabled;
    }

    public int getMetricsCacheTtlSeconds() {
        return metricsCacheTtlSeconds;
    }

    public void setMetricsCacheTtlSeconds(int metricsCacheTtlSeconds) {
        this.metricsCacheTtlSeconds = metricsCacheTtlSeconds;
    }

    public String getWeatherCondition() {
        return weatherCondition;
    }

    public void setWeatherCondition(String weatherCondition) {
        this.weatherCondition = weatherCondition;
    }

    public int getWeatherMinTemperature() {
        return weatherMinTemperature;
    }

    public void setWeatherMinTemperature(int weatherMinTemperature) {
        this.weatherMinTemperature = weatherMinTemperature;
    }

    public int getWeatherMaxTemperature() {
        return weatherMaxTemperature;
    }

    public void setWeatherMaxTemperature(int weatherMaxTemperature) {
        this.weatherMaxTemperature = weatherMaxTemperature;
    }

    public String getWeatherIcon() {
        return weatherIcon;
    }

    public void setWeatherIcon(String weatherIcon) {
        this.weatherIcon = weatherIcon;
    }
}
