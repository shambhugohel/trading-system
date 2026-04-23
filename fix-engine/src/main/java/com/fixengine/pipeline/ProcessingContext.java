package com.fixengine.pipeline;

import com.fixengine.model.Order;
import com.fixengine.model.RawMessage;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ProcessingContext {
    private final String rawFix;
    private final long startTime;
    private RawMessage rawMessage;
    private Order order;

    public ProcessingContext(String rawFix) {
        this.rawFix = rawFix;
        this.startTime = System.nanoTime();
    }
}
