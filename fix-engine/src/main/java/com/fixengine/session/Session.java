package com.fixengine.session;

import com.fixengine.model.ExecutionReport;
import com.fixengine.model.Reject;

public interface Session {
    void send(ExecutionReport report);
    void send(Reject reject);
}
