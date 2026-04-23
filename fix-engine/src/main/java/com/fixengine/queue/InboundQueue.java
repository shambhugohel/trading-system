package com.fixengine.queue;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class InboundQueue {
    private final BlockingQueue<String> queue;

    public InboundQueue(int capacity) {
        this.queue = new ArrayBlockingQueue<>(capacity);
    }

    public void enqueue(String rawFix) throws InterruptedException {
        queue.put(rawFix);
    }

    public String dequeue() throws InterruptedException {
        return queue.take();
    }
}
