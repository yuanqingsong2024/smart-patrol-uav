package com.smartpatrol.shared.domain;

import java.time.Instant;

public interface DomainEvent {
    String type();

    Instant occurredAt();
}
