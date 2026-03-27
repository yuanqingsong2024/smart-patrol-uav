package com.smartpatrol.dashboard.application;

import java.time.Instant;

public record AlertFeedItem(
    String id,
    String level,
    String message,
    String source,
    Instant timestamp
) {
}
