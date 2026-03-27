package com.smartpatrol.dashboard.application;

public record WeatherSnapshot(
    String icon,
    int minTemperature,
    int maxTemperature,
    String condition
) {
}
