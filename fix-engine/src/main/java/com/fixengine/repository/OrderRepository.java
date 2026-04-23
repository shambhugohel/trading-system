package com.fixengine.repository;

import com.fixengine.event.DomainEvent;

public interface OrderRepository {
    void save(DomainEvent event);
}
