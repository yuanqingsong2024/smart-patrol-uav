package com.smartpatrol.plan.domain;

public enum PlanScheduleFrequency {
    ONCE,
    DAILY,
    WEEKLY,
    MONTHLY;

    public static PlanScheduleFrequency from(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().toUpperCase();
        if ("ONCE".equals(normalized) || "ONE_TIME".equals(normalized)) {
            return ONCE;
        }
        if ("DAILY".equals(normalized)) {
            return DAILY;
        }
        if ("WEEKLY".equals(normalized)) {
            return WEEKLY;
        }
        if ("MONTHLY".equals(normalized)) {
            return MONTHLY;
        }
        return null;
    }

    public String toValue() {
        return name().toLowerCase();
    }
}
