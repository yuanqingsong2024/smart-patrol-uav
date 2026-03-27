package com.smartpatrol.plan.application;

import java.time.Instant;
import java.time.LocalDate;

public record PlanScheduleWindow(
    Instant runAt,
    Instant windowStart,
    Instant windowEnd,
    LocalDate date
) {}
