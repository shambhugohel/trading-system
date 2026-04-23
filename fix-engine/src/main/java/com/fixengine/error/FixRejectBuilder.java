package com.fixengine.error;

import com.fixengine.model.Reject;

public interface FixRejectBuilder {
    Reject buildReject(Exception e);
}
