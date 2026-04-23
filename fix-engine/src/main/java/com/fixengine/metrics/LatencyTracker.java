package com.fixengine.metrics;

import org.HdrHistogram.Histogram;

import java.util.concurrent.TimeUnit;

public class LatencyTracker {
    
    // Records values from 1 nanosecond up to 1 hour, with 3 significant digits
    private final Histogram histogram = new Histogram(TimeUnit.HOURS.toNanos(1), 3);

    public void recordLatency(long latencyNanos) {
        histogram.recordValue(latencyNanos);
    }

    public void printReport(String name) {
        System.out.println("=== " + name + " Latency Report ===");
        System.out.println("Count: " + histogram.getTotalCount());
        System.out.println("Mean:  " + histogram.getMean() + " ns");
        System.out.println("p50:   " + histogram.getValueAtPercentile(50.0) + " ns");
        System.out.println("p90:   " + histogram.getValueAtPercentile(90.0) + " ns");
        System.out.println("p99:   " + histogram.getValueAtPercentile(99.0) + " ns");
        System.out.println("p99.9: " + histogram.getValueAtPercentile(99.9) + " ns");
        System.out.println("Max:   " + histogram.getMaxValue() + " ns");
        System.out.println("================================");
    }
}
