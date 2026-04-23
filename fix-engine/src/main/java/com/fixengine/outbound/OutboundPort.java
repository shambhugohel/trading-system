package com.fixengine.outbound;

import com.fixengine.model.ExecutionReport;
import com.fixengine.model.Reject;

public interface OutboundPort {
    void sendExecutionReport(ExecutionReport report);
    void sendReject(Reject reject);
}
