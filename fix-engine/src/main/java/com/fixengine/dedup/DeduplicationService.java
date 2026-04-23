package com.fixengine.dedup;

import com.fixengine.model.ExecutionReport;
import com.fixengine.model.RawMessage;

import java.util.concurrent.ConcurrentHashMap;

public class DeduplicationService {
    private final ConcurrentHashMap<String, DedupEntry> seenOrders = new ConcurrentHashMap<>();

    /**
     * Pure function to check duplication without side effects.
     */
    public DuplicateResult check(RawMessage raw) {
        if (raw.getClOrdId() == null) return new DuplicateResult(false, null);
        
        DedupEntry entry = seenOrders.get(raw.getClOrdId());
        if (entry != null) {
            return new DuplicateResult(true, entry.getResponse());
        }
        
        seenOrders.putIfAbsent(raw.getClOrdId(), new DedupEntry());
        return new DuplicateResult(false, null);
    }
    
    public void saveResponse(String clOrdId, ExecutionReport report) {
        if (clOrdId == null) return;
        DedupEntry entry = seenOrders.get(clOrdId);
        if (entry != null) {
            entry.setResponse(report);
        }
    }
}
