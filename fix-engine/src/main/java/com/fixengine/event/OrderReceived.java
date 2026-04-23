package com.fixengine.event;

import com.fixengine.model.Order;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OrderReceived implements DomainEvent {
    private String eventId;
    private long timestamp;
    private Order order;

    public OrderReceived(Order order) {
        this.eventId = UUID.randomUUID().toString();
        this.timestamp = System.currentTimeMillis();
        this.order = order;
    }
}
