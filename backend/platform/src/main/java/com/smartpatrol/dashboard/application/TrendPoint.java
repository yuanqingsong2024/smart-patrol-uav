package com.smartpatrol.dashboard.application;

public record TrendPoint(
    String date,
    long created,
    long completed
) {
}
