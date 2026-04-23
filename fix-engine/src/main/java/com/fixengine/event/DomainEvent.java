package com.fixengine.event;

public interface DomainEvent {
    String getEventId();
    long getTimestamp();
}
