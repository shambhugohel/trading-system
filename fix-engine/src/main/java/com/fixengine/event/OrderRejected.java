package com.fixengine.event;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class OrderRejected implements DomainEvent {
    private String eventId;
    private long timestamp;
    private String clOrdId;
    private String reason;

    public OrderRejected(String clOrdId, String reason) {
        this.eventId = UUID.randomUUID().toString();
        this.timestamp = System.currentTimeMillis();
        this.clOrdId = clOrdId;
        this.reason = reason;
    }
}
