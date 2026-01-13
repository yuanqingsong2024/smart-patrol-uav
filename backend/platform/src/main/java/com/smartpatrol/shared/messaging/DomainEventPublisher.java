package com.smartpatrol.shared.messaging;

import com.smartpatrol.shared.domain.DomainEvent;

public interface DomainEventPublisher {
    void publish(DomainEvent event);
}
