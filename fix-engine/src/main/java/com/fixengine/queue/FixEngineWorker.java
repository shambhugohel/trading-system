package com.fixengine.queue;

import com.fixengine.pipeline.FixMessageHandler;
import com.fixengine.pipeline.ProcessingContext;

public class FixEngineWorker implements Runnable {

    private final InboundQueue queue;
    private final FixMessageHandler handler;
    private volatile boolean running = true;

    public FixEngineWorker(InboundQueue queue, FixMessageHandler handler) {
        this.queue = queue;
        this.handler = handler;
    }

    @Override
    public void run() {
        while (running) {
            try {
                String rawFix = queue.dequeue();
                ProcessingContext ctx = new ProcessingContext(rawFix);
                handler.handle(ctx);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                running = false;
            } catch (Exception e) {
                // Should use SystemErrorHandler here or robust logging
                e.printStackTrace();
            }
        }
    }

    public void stop() {
        this.running = false;
    }
}
