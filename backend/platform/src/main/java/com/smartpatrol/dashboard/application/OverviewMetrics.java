package com.smartpatrol.dashboard.application;

public record OverviewMetrics(
    long deviceTotal,
    long deviceOnline,
    long deviceOffline,
    long pilotTotal,
    long pilotAssigned,
    long planTotal,
    long planSubmitted,
    long taskTotal,
    long taskRunning,
    long taskCompleted,
    long alertOpen,
    double totalFlightDistanceKm,
    double totalFlightHours
) {
}
