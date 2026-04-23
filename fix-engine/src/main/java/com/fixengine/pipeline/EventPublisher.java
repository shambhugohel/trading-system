package com.fixengine.pipeline;

import com.fixengine.event.DomainEvent;

public interface EventPublisher {
    void publish(DomainEvent event);
}
