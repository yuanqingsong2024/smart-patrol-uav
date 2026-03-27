package com.smartpatrol.dashboard.application;

public record MapCluster(
    Double latitude,
    Double longitude,
    long total,
    long online,
    long offline,
    long maintenance
) {
}
