package com.fixengine.repository;

import com.fixengine.model.Order;

public interface OrderRepository {
    void save(Order order);
}
