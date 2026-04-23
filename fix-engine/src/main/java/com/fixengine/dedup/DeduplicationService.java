package com.fixengine.dedup;

import com.fixengine.model.ExecutionReport;
import com.fixengine.model.RawMessage;
import com.fixengine.session.Session;

import java.util.concurrent.ConcurrentHashMap;

public class DeduplicationService {
    private final ConcurrentHashMap<String, DedupEntry> seenOrders = new ConcurrentHashMap<>();

    /**
     * Checks if this order is a duplicate. If it is, and we have a previous response,
     * it resends the response to the provided session.
     * 
     * @return true if duplicate, false if new
     */
    public boolean handleDuplicate(RawMessage raw, Session session) {
        if (raw.getClOrdId() == null) return false;
        
        DedupEntry entry = seenOrders.get(raw.getClOrdId());
        if (entry != null) {
            // Replay response if we have it
            if (entry.getResponse() != null && session != null) {
                // In FIX, PossDupFlag=Y should be set here ideally, but for now we resend
                session.send(entry.getResponse());
            }
            return true;
        }
        
        // Optimistically put an empty entry. In a real system, you update this entry with the ExecReport later.
        seenOrders.putIfAbsent(raw.getClOrdId(), new DedupEntry());
        return false;
    }
    
    public void saveResponse(String clOrdId, ExecutionReport report) {
        if (clOrdId == null) return;
        DedupEntry entry = seenOrders.get(clOrdId);
        if (entry != null) {
            entry.setResponse(report);
        }
    }
}
