package com.fixengine.outbound;

import com.fixengine.model.Reject;

public interface RejectBuilder {
    Reject buildReject(String reason, String refMsgType, int refTagId);
}
