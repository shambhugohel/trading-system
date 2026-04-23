package com.fixengine.metrics;

import org.HdrHistogram.Histogram;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class LatencyTracker {
    
    private final ConcurrentHashMap<String, Histogram> histograms = new ConcurrentHashMap<>();

    private Histogram getHistogram(String msgType) {
        String key = msgType != null ? msgType : "UNKNOWN";
        return histograms.computeIfAbsent(key, k -> new Histogram(TimeUnit.HOURS.toNanos(1), 3));
    }

    public void recordLatency(long latencyNanos, String msgType) {
        getHistogram(msgType).recordValue(latencyNanos);
    }

    public void printReport(String name, String msgType) {
        Histogram histogram = getHistogram(msgType);
        System.out.println("=== " + name + " [" + msgType + "] Latency Report ===");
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
