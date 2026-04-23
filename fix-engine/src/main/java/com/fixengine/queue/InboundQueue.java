package com.fixengine.queue;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ArrayBlockingQueue;

public class InboundQueue {
    private static final Logger logger = LoggerFactory.getLogger(InboundQueue.class);
    private final ArrayBlockingQueue<String> queue;

    public InboundQueue(int capacity) {
        this.queue = new ArrayBlockingQueue<>(capacity);
    }

    /**
     * Non-blocking enqueue. If queue is full, logs error and returns false.
     * This protects the QuickFIX/J I/O thread from blocking.
     */
    public boolean offer(String rawFix) {
        if (!queue.offer(rawFix)) {
            logger.error("CRITICAL: Inbound queue full. Dropping message: {}", rawFix);
            // In a production system, this gap will trigger a ResendRequest later 
            // if QuickFIX/J doesn't receive the ACK for this sequence number.
            return false;
        }
        return true;
    }

    /**
     * Blocking dequeue for the worker thread.
     */
    public String dequeue() throws InterruptedException {
        return queue.take();
    }
}
