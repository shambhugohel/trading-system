package com.fixengine.dedup;

import com.fixengine.model.ExecutionReport;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class DuplicateResult {
    private final boolean duplicate;
    private final ExecutionReport cachedResponse;
}
